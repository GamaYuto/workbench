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
package workbench.dbms.derby;

import java.util.Properties;

import workbench.AppArguments;

import workbench.db.ConnectionMgr;
import workbench.db.ConnectionProfile;
import workbench.db.WbConnection;

import workbench.sql.BatchRunner;

import workbench.util.ArgumentParser;
import workbench.util.WbFile;

public class DerbyTestUtil
{
  public static final String PROFILE_NAME = "WBJUnitDerby";

  /**
   * Return a connection to an embedded Derby engine
   */
  public static WbConnection getDerbyConnection(String basedir)
  {
    try
    {
      WbConnection con = ConnectionMgr.getInstance().findConnection(PROFILE_NAME);
      if (con != null) return con;

      ArgumentParser parser = new AppArguments();
      parser.parse("-driverClass=org.apache.derby.jdbc.ClientDriver -url='jdbc:derby:memory:" + PROFILE_NAME + ";create=true'");
      ConnectionProfile prof = BatchRunner.createCmdLineProfile(parser);
      prof.setName(PROFILE_NAME);
      WbFile dir = new WbFile(basedir);
      System.setProperty("derby.system.home", dir.getFullPath());
      ConnectionMgr.getInstance().addProfile(prof);
      con = ConnectionMgr.getInstance().getConnection(prof, PROFILE_NAME, null);
      return con;
    }
    catch (Throwable th)
    {
      th.printStackTrace();
      return null;
    }
  }

  public static void clearProperties()
  {
    Properties props = System.getProperties();
    props.remove("derby.system.home");
  }
}
