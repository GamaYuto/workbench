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

import workbench.dbms.derby.DerbyTableSourceBuilder;
import workbench.dbms.exasol.ExasolTableSourceBuilder;
import workbench.dbms.firebird.FirebirdTableSourceBuilder;
import workbench.dbms.greenplum.GreenplumTableSourceBuilder;
import workbench.dbms.h2database.H2TableSourceBuilder;
import workbench.dbms.hana.HanaTableSourceBuilder;
import workbench.dbms.hsqldb.HsqlTableSourceBuilder;
import workbench.dbms.ibm.Db2TableSourceBuilder;
import workbench.dbms.ibm.InformixTableSourceBuilder;
import workbench.dbms.mssql.SqlServerTableSourceBuilder;
import workbench.dbms.mysql.MySQLTableSourceBuilder;
import workbench.dbms.oracle.OracleTableSourceBuilder;
import workbench.dbms.postgres.PostgresTableSourceBuilder;
import workbench.dbms.redshift.RedshiftTableSourceBuilder;

/**
 * A factory to create a TableSourceBuilder.
 */
public class TableSourceBuilderFactory
{

  public static TableSourceBuilder getBuilder(WbConnection con)
  {
    switch (DBID.fromConnection(con))
    {
      case Postgres:
      case Yugabyte:
        return new PostgresTableSourceBuilder(con);
      case Greenplum:
        return new GreenplumTableSourceBuilder(con);
      case Redshift:
        if (con.getDbSettings().isTableSourceRetrievalCustomized())
        {
          return new TableSourceBuilder(con);
        }
        return new RedshiftTableSourceBuilder(con);
      case Derby:
        return new DerbyTableSourceBuilder(con);
      case Oracle:
        return new OracleTableSourceBuilder(con);
      case H2:
        return new H2TableSourceBuilder(con);
      case MySQL:
      case MariaDB:
        return new MySQLTableSourceBuilder(con);
      case SQL_Server:
        return new SqlServerTableSourceBuilder(con);
      case HSQLDB:
        return new HsqlTableSourceBuilder(con);
      case DB2_LUW:
      case DB2_ISERIES:
        return new Db2TableSourceBuilder(con);
      case Informix:
        return new InformixTableSourceBuilder(con);
      case Firebird:
        return new FirebirdTableSourceBuilder(con);
      case HANA:
        return new HanaTableSourceBuilder(con);
      case Exasol:
        return new ExasolTableSourceBuilder(con);
      default:
        return new TableSourceBuilder(con);
    }
  }

}
