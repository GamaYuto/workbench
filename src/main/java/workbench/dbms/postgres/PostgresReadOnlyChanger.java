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
package workbench.dbms.postgres;

import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.db.JdbcUtils;
import workbench.db.ReadOnlyChanger;
import workbench.db.WbConnection;

import workbench.util.StringUtil;

public class PostgresReadOnlyChanger
  implements ReadOnlyChanger
{
  @Override
  public void setReadOnly(WbConnection conn, boolean flag)
    throws SQLException
  {
    if (conn == null) return;

    // If readOnlyMode=always is set, read only mode can be fully controlled using Connection.setReadOnly()
    // otherwise this depends on the state of the autoCommit
    // However with the default value of "transaction"
    if (!conn.getAutoCommit() || StringUtil.equalStringIgnoreCase("always", getReadOnlyMode(conn)))
    {
      conn.rollbackSilently();
      LogMgr.logInfo(new CallerInfo(){}, "Calling setReadOnly(" + flag + ") for connection: " + conn.getId() + " to switch read only state");
      conn.getSqlConnection().setReadOnly(flag);
    }
    else
    {
      // When autocommit is enabled, the read only state can only be changed throug a SQL statement
      String sql;
      if (flag)
      {
        sql = conn.getDbSettings().getSetReadOnlySQL();
      }
      else
      {
        sql = conn.getDbSettings().getSetReadWriteSQL();
      }

      if (StringUtil.isNotBlank(sql))
      {
        LogMgr.logInfo(new CallerInfo(){}, "Setting connection to " + (flag ? "read only" : "read/write") + " using: " + sql);
        try (Statement stmt = conn.createStatement();)
        {
          stmt.execute(sql);
        }
        catch (Exception ex)
        {
          LogMgr.logError(new CallerInfo(){}, "Can not change read only state using: " + sql, ex);
        }
      }
    }
  }

  private String getReadOnlyMode(WbConnection con)
  {
    if (con == null) return null;
    Map<String, String> parameters = JdbcUtils.getUrlParameters(con.getUrl());
    return parameters.getOrDefault("readOnlyMode", "transaction");
  }

}
