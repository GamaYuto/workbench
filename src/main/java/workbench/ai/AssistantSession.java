/*
 * This file is part of SQL Workbench/J, https://www.sql-workbench.eu
 *
 * Copyright 2002-2026 Thomas Kellerer
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package workbench.ai;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.db.ConnectionMgr;
import workbench.db.ConnectionProfile;
import workbench.db.WbConnection;

import workbench.util.ExceptionUtil;
import workbench.util.WbThread;

/**
 * Gives the assistant its own connection to the database and reads the structure of the schema in advance.
 * <br/>
 * The assistant never uses the connection in which the user runs statements: reading the structure of a large
 * database can take long, and the user must never have to wait for it (or for a driver that does not answer).
 * If something hangs, only the connection of the assistant is closed and opened again.
 * <br/>
 * One session is shared by all tabs that use the same connection profile.
 *
 * @see SqlAssistant
 */
public class AssistantSession
{
  private static final Map<String, AssistantSession> SESSIONS = new HashMap<>();
  private static final AtomicInteger COUNTER = new AtomicInteger();

  private final ConnectionProfile profile;
  private final String key;
  private int users;
  private final Object connectLock = new Object();
  private volatile WbConnection readConnection;
  private volatile SqlAssistant assistant;
  private volatile boolean closed;
  private volatile boolean warm;
  private volatile boolean loading;

  private AssistantSession(ConnectionProfile profile, String key)
  {
    this.profile = profile;
    this.key = key;
  }

  /**
   * Returns the session for the profile of the connection. Every call must be paired with a call to {@link #release}.
   *
   * @return the session, or null if the connection has no profile
   */
  public static synchronized AssistantSession acquire(WbConnection connection)
  {
    if (connection == null) return null;
    ConnectionProfile profile = connection.getProfile();
    if (profile == null) return null;

    String key = profile.getKey().toString();
    AssistantSession session = SESSIONS.get(key);
    if (session == null || session.closed)
    {
      session = new AssistantSession(profile, key);
      SESSIONS.put(key, session);
    }
    session.users++;
    return session;
  }

  /**
   * Gives the session back. The connection of the assistant is closed when nobody uses the session anymore.
   */
  public static synchronized void release(AssistantSession session)
  {
    if (session == null) return;
    session.users--;
    if (session.users <= 0)
    {
      SESSIONS.remove(session.key, session);
      session.close();
    }
  }

  /**
   * Returns the assistant that works with the own connection, which is opened if needed.
   * <br/>
   * This talks to the database, it must not be called in the event dispatching thread.
   */
  public SqlAssistant getAssistant()
    throws SQLException
  {
    SqlAssistant current = assistant;
    if (current != null && !current.getConnection().isClosed()) return current;

    synchronized (connectLock)
    {
      current = assistant;
      if (current != null && !current.getConnection().isClosed()) return current;
      if (closed) throw new SQLException("The session of the AI assistant is closed");

      warm = false;
      WbConnection con = openConnection();
      current = new SqlAssistant(con);
      readConnection = con;
      assistant = current;
      return current;
    }
  }

  /**
   * The assistant, if the connection is already open (this never waits).
   */
  public SqlAssistant peekAssistant()
  {
    return assistant;
  }

  /**
   * True if the structure of the schema was read in advance.
   */
  public boolean isWarm()
  {
    return warm;
  }

  private WbConnection openConnection()
    throws SQLException
  {
    String id = "AI-assistant-" + COUNTER.incrementAndGet();
    try
    {
      long start = System.currentTimeMillis();
      WbConnection con = ConnectionMgr.getInstance().getConnection(profile, id);
      try
      {
        // nothing is changed with this connection, so there is no need for a transaction
        con.setAutoCommit(true);
      }
      catch (Exception ex)
      {
        LogMgr.logDebug(new CallerInfo(){}, "Could not switch the connection of the AI assistant to autocommit", ex);
      }
      LogMgr.logInfo(new CallerInfo(){}, "The AI assistant opened its own connection (" + id + ") in " + (System.currentTimeMillis() - start) + "ms");
      return con;
    }
    catch (SQLException ex)
    {
      throw ex;
    }
    catch (Exception ex)
    {
      throw new SQLException(ExceptionUtil.getDisplay(ex), ex);
    }
  }

  /**
   * Starts reading the structure of the current schema in the background, if that is not done yet.
   * The user can keep working while this runs, only the own connection of the assistant is used.
   */
  public synchronized void preload()
  {
    if (closed || warm || loading) return;
    loading = true;

    WbThread thread = new WbThread("AI assistant schema")
    {
      @Override
      public void run()
      {
        try
        {
          long start = System.currentTimeMillis();
          SqlAssistant current = getAssistant();
          current.warmUp(current.getCurrentTarget());
          warm = true;
          LogMgr.logInfo(new CallerInfo(){}, "The AI assistant read the structure of the schema in " + (System.currentTimeMillis() - start) + "ms");
        }
        catch (Exception ex)
        {
          LogMgr.logWarning(new CallerInfo(){}, "The AI assistant could not read the structure in advance: " + ExceptionUtil.getDisplay(ex));
        }
        finally
        {
          loading = false;
        }
      }
    };
    thread.setPriority(Thread.MIN_PRIORITY);
    thread.start();
  }

  /**
   * Forgets what was read and reads it again in the background.
   */
  public void refresh()
  {
    SqlAssistant current = assistant;
    if (current != null) current.refresh();
    warm = false;
    preload();
  }

  /**
   * Gives up the own connection, e.g. because it does not answer. It is closed in the background
   * (closing can wait for the driver) and a new one is opened with the next request.
   */
  public void abort()
  {
    WbConnection con = readConnection;
    readConnection = null;
    assistant = null;
    warm = false;
    if (con == null) return;

    LogMgr.logWarning(new CallerInfo(){}, "The AI assistant closes its connection (" + con.getId() + ") because it did not answer");
    closeInBackground(con);
  }

  private void close()
  {
    closed = true;
    WbConnection con = readConnection;
    readConnection = null;
    assistant = null;
    if (con != null) closeInBackground(con);
  }

  private static void closeInBackground(final WbConnection con)
  {
    WbThread thread = new WbThread("AI assistant disconnect")
    {
      @Override
      public void run()
      {
        try
        {
          ConnectionMgr.getInstance().disconnect(con);
        }
        catch (Exception ex)
        {
          LogMgr.logWarning(new CallerInfo(){}, "Could not close the connection of the AI assistant", ex);
        }
      }
    };
    thread.start();
  }
}
