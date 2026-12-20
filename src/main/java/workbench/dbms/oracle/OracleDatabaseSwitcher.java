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
package workbench.dbms.oracle;

import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.db.DbSwitcher;
import workbench.db.JdbcUtils;
import workbench.db.WbConnection;

import workbench.storage.DataStore;

import workbench.util.CollectionUtil;

public class OracleDatabaseSwitcher
  implements DbSwitcher
{
  @Override
  public boolean supportsSwitching(WbConnection connection)
  {
    if (!OracleUtils.isCommonUser(connection))
    {
      return false;
    }
    if (connection.isBusy()) return false;

    return OracleUtils.hasMultipleContainers(connection);
  }

  @Override
  public boolean needsReconnect()
  {
    return false;
  }

  @Override
  public boolean switchDatabase(final WbConnection connection, String dbName)
    throws SQLException
  {
    Statement stmt = null;
    String sql = "alter session set container = " + dbName;

    try
    {
      String oldContainer = getCurrentDatabase(connection);

      stmt = connection.createStatement();
      stmt.execute(sql);

      String newContainer = getCurrentDatabase(connection);
      connection.containerChanged(oldContainer, newContainer);
    }
    catch (SQLException ex)
    {
      LogMgr.logWarning(new CallerInfo(){}, "Could not change PDB to " + dbName + " using:\n" + sql, ex);
      throw ex;
    }
    finally
    {
      JdbcUtils.close(stmt);
    }
    return true;
  }

  @Override
  public String getUrlForDatabase(String originalUrl, String dbName)
  {
    return null;
  }

  @Override
  public List<String> getAvailableDatabases(WbConnection connection)
  {
    try
    {
      Set<String> names = CollectionUtil.caseInsensitiveSet();
      DataStore pdbs = OracleUtils.getPDBs(connection);
      if (pdbs != null)
      {
        for (int row=0; row < pdbs.getRowCount(); row++)
        {
          names.add(pdbs.getValueAsString(row, "name"));
        }
        if (pdbs.getRowCount() == 0)
        {
          names.add(OracleUtils.getCurrentContainer(connection));
        }
      }
      names.add("CDB$ROOT");
      List<String> result = new ArrayList<>(names);
      Collections.sort(result);
      return result;
    }
    catch (SQLException ex)
    {
      LogMgr.logWarning(new CallerInfo(){}, "Could not retrieve PDBs", ex);
      return null;
    }
  }

  @Override
  public String getCurrentDatabase(WbConnection connection)
  {
    return OracleUtils.getCurrentContainer(connection);
  }


}
