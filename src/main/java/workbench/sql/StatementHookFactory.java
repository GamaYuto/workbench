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
package workbench.sql;

import workbench.dbms.firebird.FirebirdStatementHook;
import workbench.dbms.mssql.SqlServerStatementHook;
import workbench.dbms.mssql.SqlServerUtil;
import workbench.dbms.oracle.OracleStatementHook;
import workbench.dbms.postgres.PostgresStatementHook;
import workbench.resource.Settings;

import workbench.db.DBID;
import workbench.db.WbConnection;

public class StatementHookFactory
{
  public static final StatementHook DEFAULT_HOOK = new DefaultStatementHook();

  public static StatementHook getStatementHook(StatementRunner runner)
  {
    WbConnection conn = runner.getConnection();
    if (conn == null) return DEFAULT_HOOK;
    if (conn.getMetadata() == null) return DEFAULT_HOOK;

    switch (DBID.fromConnection(conn))
    {
      case Oracle:
        return new OracleStatementHook();
      case SQL_Server:
        if (SqlServerUtil.isSqlServer2008(conn))
        {
          // The hack for the MERGE statement is only necessary for SQL Server 2008 and above
          return new SqlServerStatementHook();
        }
      case Firebird:
        return new FirebirdStatementHook(conn);
      case Postgres:
        if (Settings.getInstance().getBoolProperty("workbench.db.postgresql.enable.listen", true))
        {
          return new PostgresStatementHook(conn);
        }
    }
    return DEFAULT_HOOK;
  }
}
