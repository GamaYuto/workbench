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
package workbench.dbms.firebird;

import java.util.List;

import workbench.AppArguments;
import workbench.TestUtil;

import workbench.db.ConnectionMgr;
import workbench.db.ConnectionProfile;
import workbench.db.DbObject;
import workbench.db.GenericObjectDropper;
import workbench.db.WbConnection;

import workbench.sql.BatchRunner;

import workbench.util.ArgumentParser;

public class FirebirdTestUtil
{

  public static final String TEST_USER = "wbjunit";
  public static final String TEST_PWD = "wbjunit";
  public static final String TEST_HOST = "localhost";
  public static final String TEST_PORT = "3050";
  public static final String TEST_DB = "wbjunit";

  public static String getPort()
  {
    return TestUtil.getTestProperty("WB_FB_TEST_PORT", TEST_PORT);
  }

  public static String getHostname()
  {
    return TestUtil.getTestProperty("WB_FB_TEST_HOST", TEST_PORT);
  }

  public static String getDbName()
  {
    return TestUtil.getTestProperty("WB_FB_TEST_DB", TEST_PORT);
  }

  public static String getUser()
  {
    return TestUtil.getTestProperty("WB_FB_TEST_USER", TEST_USER);
  }

  public static String getPassword()
  {
    return TestUtil.getTestProperty("WB_FB_TEST_PWD", TEST_PWD);
  }

  /**
   * Return a connection to a locally running Firebird database
   */
  public static WbConnection getFirebirdConnection()
  {
    return getFirebirdConnection(getHostname(), getPort(), getDbName(), getUser(), getPassword());
  }

  public static WbConnection getFirebirdConnection(String host, String port, String dbName, String user, String pwd)
  {
    final String id = "WbJUnitFirebird";
    try
    {
      WbConnection con = ConnectionMgr.getInstance().findConnection(id);
      if (con != null) return con;

      ArgumentParser parser = new AppArguments();
      parser.parse("-url='jdbc:firebirdsql://localhost:" + port + "/" + dbName + "?charSet=UTF-8' -autocommit=false -username=" + user + " -password=" + pwd + " -driver=org.firebirdsql.jdbc.FBDriver");
      ConnectionProfile prof = BatchRunner.createCmdLineProfile(parser);
      prof.setName("WBJUnitFirebird");
      ConnectionMgr.getInstance().addProfile(prof);
      con = ConnectionMgr.getInstance().getConnection(prof, id);
      return con;
    }
    catch (Throwable th)
    {
      return null;
    }
  }

  public static void initTestCase()
    throws Exception
  {
    TestUtil util = new TestUtil("FirebirdTest");
    util.prepareEnvironment();
  }

  public static void cleanUpTestCase()
  {
    WbConnection con = getFirebirdConnection();
    dropAllObjects(con);
    ConnectionMgr.getInstance().disconnectAll();
  }

  public static void dropAllObjects(WbConnection con)
  {
    if (con == null) return;

    try
    {
      String[] types = { "TABLE", "VIEW", "SEQUENCE", "DOMAIN" };
      List<DbObject> objects= con.getMetadata().getDbObjectList(null, null, null, types);
      GenericObjectDropper dropper = new GenericObjectDropper();
      dropper.setConnection(con);
      dropper.setObjects(objects);
      dropper.setCascade(true);
      dropper.dropObjects();
      con.commit();
      con.getObjectCache().clear();
    }
    catch (Exception e)
    {
      con.rollbackSilently();
    }
  }
}
