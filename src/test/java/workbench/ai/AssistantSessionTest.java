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

import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;

import workbench.db.ConnectionMgr;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class AssistantSessionTest
  extends WbTestCase
{
  public AssistantSessionTest()
  {
    super("AssistantSessionTest");
  }

  @AfterEach
  public void tearDown()
    throws Exception
  {
    ConnectionMgr.getInstance().disconnectAll();
  }

  private WbConnection createDb()
    throws Exception
  {
    WbConnection con = getTestUtil().getConnection("AssistantSessionDb");
    TestUtil.executeScript(con,
      "create table cliente (id integer primary key, nombre varchar(60));\n" +
      "create table pedido (id integer primary key, cliente_id integer);\n" +
      "commit;\n");
    return con;
  }

  private static void waitUntilWarm(AssistantSession session)
    throws Exception
  {
    long end = System.currentTimeMillis() + 10000;
    while (!session.isWarm() && System.currentTimeMillis() < end)
    {
      Thread.sleep(20);
    }
  }

  @Test
  public void testUsesItsOwnConnection()
    throws Exception
  {
    WbConnection main = createDb();
    AssistantSession session = AssistantSession.acquire(main);
    try
    {
      SqlAssistant assistant = session.getAssistant();
      assertNotSame(main, assistant.getConnection(), "the connection of the user must never be used");
      assertNotEquals(main.getId(), assistant.getConnection().getId());
      assertEquals(List.of("CLIENTE", "PEDIDO"), assistant.listTableNames(assistant.getCurrentTarget()));
      assertSame(assistant, session.getAssistant(), "the connection is opened only once");
    }
    finally
    {
      AssistantSession.release(session);
    }
  }

  @Test
  public void testPreloadReadsTheSchemaInTheBackground()
    throws Exception
  {
    WbConnection main = createDb();
    AssistantSession session = AssistantSession.acquire(main);
    try
    {
      assertFalse(session.isWarm());
      session.preload();
      waitUntilWarm(session);
      assertTrue(session.isWarm());

      // the structure is already there: a new table is not seen until the structure is read again
      TestUtil.executeScript(main, "create table nuevo (id integer primary key); commit;");
      SqlAssistant assistant = session.getAssistant();
      AiPrompt prompt = assistant.buildPrompt(assistant.getCurrentTarget(), "x", null, null);
      assertTrue(prompt.getUser().contains("CLIENTE"));
      assertFalse(prompt.getUser().contains("NUEVO"));

      session.refresh();
      waitUntilWarm(session);
      assertTrue(session.isWarm());
      prompt = session.getAssistant().buildPrompt(assistant.getCurrentTarget(), "x", null, null);
      assertTrue(prompt.getUser().contains("NUEVO"));
    }
    finally
    {
      AssistantSession.release(session);
    }
  }

  @Test
  public void testAbortOpensANewConnection()
    throws Exception
  {
    WbConnection main = createDb();
    AssistantSession session = AssistantSession.acquire(main);
    try
    {
      SqlAssistant first = session.getAssistant();
      WbConnection firstConnection = first.getConnection();
      session.abort();
      assertNull(session.peekAssistant());

      SqlAssistant second = session.getAssistant();
      assertNotSame(first, second);
      assertNotSame(firstConnection, second.getConnection());
      assertFalse(main.isClosed(), "aborting the assistant does not close the connection of the user");

      // the old connection is closed in the background
      long end = System.currentTimeMillis() + 5000;
      while (!firstConnection.isClosed() && System.currentTimeMillis() < end) Thread.sleep(20);
      assertTrue(firstConnection.isClosed());
    }
    finally
    {
      AssistantSession.release(session);
    }
  }

  @Test
  public void testSessionIsSharedAndClosedWithTheLastUser()
    throws Exception
  {
    WbConnection main = createDb();
    AssistantSession one = AssistantSession.acquire(main);
    AssistantSession two = AssistantSession.acquire(main);
    assertSame(one, two);

    WbConnection own = one.getAssistant().getConnection();
    AssistantSession.release(one);
    assertFalse(own.isClosed(), "there is still a user");

    AssistantSession.release(two);
    long end = System.currentTimeMillis() + 5000;
    while (!own.isClosed() && System.currentTimeMillis() < end) Thread.sleep(20);
    assertTrue(own.isClosed());
    assertFalse(main.isClosed());

    // a new session starts from scratch
    AssistantSession three = AssistantSession.acquire(main);
    try
    {
      assertNotSame(one, three);
    }
    finally
    {
      AssistantSession.release(three);
    }
  }

  @Test
  public void testNoConnectionNoSession()
  {
    assertNull(AssistantSession.acquire(null));
  }
}
