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
package workbench.dbms.mssql;

import java.sql.ResultSet;
import java.sql.Statement;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.db.JdbcUtils;
import workbench.db.WbConnection;

import workbench.util.StringUtil;

public class SpHelpTextRunner
{

  public CharSequence getSource(WbConnection connection, String dbName, String schemaName, String objectName)
  {
    String currentDb = connection.getCurrentCatalog();
    CharSequence sql = null;

    boolean changeCatalog = StringUtil.stringsAreNotEqual(currentDb, dbName) && StringUtil.isNotBlank(dbName);
    Statement stmt = null;
    ResultSet rs = null;

    String query;

    if (StringUtil.isBlank(schemaName))
    {
      query = "sp_helptext [" + objectName + "]";
    }
    else
    {
      query = "sp_helptext [" + schemaName + "." + objectName + "]";
    }

    try
    {
      if (changeCatalog)
      {
        SqlServerUtil.changeDatabase(connection, dbName);
      }
      stmt = connection.createStatement();

      LogMgr.logMetadataSql(new CallerInfo(){}, "view definition", query);

      boolean hasResult = stmt.execute(query);

      if (hasResult)
      {
        rs = stmt.getResultSet();
        StringBuilder source = new StringBuilder(1000);
        while (rs.next())
        {
          String line = rs.getString(1);
          if (line != null)
          {
            source.append(rs.getString(1));
          }
        }
        StringUtil.trimTrailingWhitespace(source);
        sql = source;
      }
    }
    catch (Exception ex)
    {
      LogMgr.logMetadataError(new CallerInfo(){}, ex, "view definition", query);
      sql = ex.getMessage();
    }
    finally
    {
      if (changeCatalog)
      {
        SqlServerUtil.changeDatabase(connection, currentDb);
      }
      JdbcUtils.closeAll(rs, stmt);
    }
    return sql;
  }

}
