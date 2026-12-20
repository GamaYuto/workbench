/*
 * This file is part of SQL Workbench/J, https://www.sql-workbench.eu
 *
 * Copyright 2002-2026 Thomas Kellerer.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * You may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */
package workbench.dbms.mariadb;

import java.sql.Statement;

import workbench.AppArguments;
import workbench.TestUtil;
import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.db.ConnectionMgr;
import workbench.db.ConnectionProfile;
import workbench.db.JdbcUtils;
import workbench.db.WbConnection;

import workbench.sql.BatchRunner;

import workbench.util.ArgumentParser;

public class MariaDBTestUtil
{
  public static final String TEST_USER = "wbjunit";
  public static final String TEST_PWD = "wbjunit";
  public static final String TEST_DB = "wbjunit";
  public static final String TEST_HOST = "localhost";
  public static final String TEST_PORT = "3306";
  public static final String PROFILE_NAME = "WBJUnitMariaDB";

  public static String getPort()
  {
    return TestUtil.getTestProperty("WB_MARIADB_TEST_PORT", TEST_PORT);
  }

  public static String getHostname()
  {
    return TestUtil.getTestProperty("WB_MARIADB_TEST_HOST", TEST_HOST);
  }

  public static String getDbName()
  {
    return TestUtil.getTestProperty("WB_MARIADB_TEST_DB", TEST_DB);
  }

  public static String getUser()
  {
    return TestUtil.getTestProperty("WB_MARIADB_TEST_USER", TEST_USER);
  }

  public static String getPwed()
  {
    return TestUtil.getTestProperty("WB_MARIADB_TEST_PWD", TEST_PWD);
  }

  public static WbConnection getConnection()
  {
    return getConnection(getHostname(), getDbName(), getUser(), getPwed(), getPort(), PROFILE_NAME);
  }

  public static WbConnection getConnection(String hostName, String dbName, String username, String password, String port, String profileName)
  {
    try
    {
      WbConnection con = ConnectionMgr.getInstance().findConnection(PROFILE_NAME);
      if (con != null) return con;

      ArgumentParser parser = new AppArguments();
      parser.parse("-url='jdbc:mariadb://" + hostName + ":" + port + "/" + dbName + "' -username=" + username + " -password=" + password + " -driver=org.mariadb.jdbc.Driver");
      ConnectionProfile prof = BatchRunner.createCmdLineProfile(parser);
      prof.setName(profileName);
      ConnectionMgr.getInstance().addProfile(prof);
      con = ConnectionMgr.getInstance().getConnection(prof, PROFILE_NAME);
      return con;
    }
    catch (Throwable th)
    {
      LogMgr.logError(new CallerInfo(){}, "Could not create MariaDB connection", th);
      return null;
    }
  }

  public static void cleanUpTestCase()
  {
    WbConnection con = getConnection();
    reCreateDatabase(con, getDbName());
    ConnectionMgr.getInstance().disconnectAll();
  }

  public static void reCreateDatabase(WbConnection con)
  {
    reCreateDatabase(con, getDbName());
  }

  public static void reCreateDatabase(WbConnection con, String dbName)
  {
    if (con == null) return;

    Statement stmt = null;
    try
    {
      stmt = con.createStatement();
      stmt.execute("create or replace database " + dbName);
      con.commit();
      con.getObjectCache().clear();
    }
    catch (Exception e)
    {
      con.rollbackSilently();
    }
    finally
    {
      JdbcUtils.closeStatement(stmt);
    }
  }
}
