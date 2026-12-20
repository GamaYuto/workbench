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
package workbench.db;

import java.sql.SQLException;

import workbench.dbms.firebird.FirebirdSequenceAdjuster;
import workbench.dbms.h2database.H2SequenceAdjuster;
import workbench.dbms.hsqldb.HsqlSequenceAdjuster;
import workbench.dbms.ibm.Db2SequenceAdjuster;
import workbench.dbms.mssql.SqlServerSequenceAdjuster;
import workbench.dbms.postgres.PostgresSequenceAdjuster;

public interface SequenceAdjuster
{
  int adjustTableSequences(WbConnection connection, TableIdentifier table, boolean includeCommit)
    throws SQLException;

  public static class Factory
  {
    public static SequenceAdjuster getSequenceAdjuster(WbConnection conn)
    {
      switch (DBID.fromConnection(conn))
      {
        case Postgres:
        case Greenplum:
        case Redshift:
          return new PostgresSequenceAdjuster();

        case H2:
          return new H2SequenceAdjuster();

        case HSQLDB:
          if (JdbcUtils.hasMinimumServerVersion(conn, "2.0"))
          {
            return new HsqlSequenceAdjuster();
          }
          break;

        case DB2_LUW:
          return new Db2SequenceAdjuster();

        case Firebird:
          if (JdbcUtils.hasMinimumServerVersion(conn, "3.0"))
          {
            return new FirebirdSequenceAdjuster();
          }
          break;
        case SQL_Server:
          return new SqlServerSequenceAdjuster();
      }
      return null;
    }
  }

}
