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
package workbench.db.dependency;

import workbench.dbms.firebird.FirebirdDependencyReader;
import workbench.dbms.hana.HanaDependencyReader;
import workbench.dbms.hsqldb.HsqlDependencyReader;
import workbench.dbms.mssql.SqlServerDependencyReader;
import workbench.dbms.mssql.SqlServerUtil;
import workbench.dbms.oracle.OracleDependencyReader;
import workbench.dbms.postgres.PostgresDependencyReader;

import workbench.db.DBID;
import workbench.db.JdbcUtils;
import workbench.db.WbConnection;

public class DependencyReaderFactory
{
  public static DependencyReader getReader(WbConnection connection)
  {
    if (connection == null) return null;

    switch (DBID.fromConnection(connection))
    {
      case Oracle:
        return new OracleDependencyReader();
      case Postgres:
        if (JdbcUtils.hasMinimumServerVersion(connection, "8.4"))
        {
          return new PostgresDependencyReader(connection);
        }
      case Firebird:
        return new FirebirdDependencyReader();
      case SQL_Server:
        if (SqlServerUtil.isSqlServer2008(connection))
        {
          return new SqlServerDependencyReader();
        }
      case HSQLDB:
        return new HsqlDependencyReader();
      case HANA:
        return new HanaDependencyReader();
    }
    return null;
  }
}
