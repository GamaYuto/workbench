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

import workbench.dbms.clickhouse.ClickhouseViewReader;
import workbench.dbms.cubrid.CubridSequenceReader;
import workbench.dbms.derby.DerbyConstraintReader;
import workbench.dbms.derby.DerbySequenceReader;
import workbench.dbms.derby.DerbySynonymReader;
import workbench.dbms.duckdb.DuckDBSequenceReader;
import workbench.dbms.firebird.FirebirdConstraintReader;
import workbench.dbms.firebird.FirebirdIndexReader;
import workbench.dbms.firebird.FirebirdProcedureReader;
import workbench.dbms.firebird.FirebirdSequenceReader;
import workbench.dbms.firstsql.FirstSqlConstraintReader;
import workbench.dbms.h2database.H2ConstraintReader;
import workbench.dbms.h2database.H2IndexReader;
import workbench.dbms.h2database.H2SequenceReader;
import workbench.dbms.h2database.H2UniqueConstraintReader;
import workbench.dbms.hana.HanaProcedureReader;
import workbench.dbms.hana.HanaSequenceReader;
import workbench.dbms.hana.HanaSynonymReader;
import workbench.dbms.hana.HanaViewReader;
import workbench.dbms.hsqldb.HsqlConstraintReader;
import workbench.dbms.hsqldb.HsqlIndexReader;
import workbench.dbms.hsqldb.HsqlProcedureReader;
import workbench.dbms.hsqldb.HsqlSequenceReader;
import workbench.dbms.hsqldb.HsqlSynonymReader;
import workbench.dbms.hsqldb.HsqlUniqueConstraintReader;
import workbench.dbms.ibm.DB2UniqueConstraintReader;
import workbench.dbms.ibm.Db2ConstraintReader;
import workbench.dbms.ibm.Db2IndexReader;
import workbench.dbms.ibm.Db2ProcedureReader;
import workbench.dbms.ibm.Db2SequenceReader;
import workbench.dbms.ibm.Db2SynonymReader;
import workbench.dbms.ibm.Db2ViewReader;
import workbench.dbms.ibm.InformixConstraintReader;
import workbench.dbms.ibm.InformixProcedureReader;
import workbench.dbms.ibm.InformixSequenceReader;
import workbench.dbms.ibm.InformixSynonymReader;
import workbench.dbms.ibm.InformixUniqueConstraintReader;
import workbench.dbms.ingres.IngresSequenceReader;
import workbench.dbms.ingres.IngresSynonymReader;
import workbench.dbms.mariadb.MariaDBSequenceReader;
import workbench.dbms.monetdb.MonetDbIndexReader;
import workbench.dbms.monetdb.MonetDbProcedureReader;
import workbench.dbms.monetdb.MonetDbSequenceReader;
import workbench.dbms.mssql.SqlServerConstraintReader;
import workbench.dbms.mssql.SqlServerIndexReader;
import workbench.dbms.mssql.SqlServerProcedureReader;
import workbench.dbms.mssql.SqlServerSequenceReader;
import workbench.dbms.mssql.SqlServerSynonymReader;
import workbench.dbms.mssql.SqlServerUniqueConstraintReader;
import workbench.dbms.mssql.SqlServerViewReader;
import workbench.dbms.mysql.MySQLConstraintReader;
import workbench.dbms.mysql.MySQLIndexReader;
import workbench.dbms.mysql.MySQLViewReader;
import workbench.dbms.mysql.MySqlProcedureReader;
import workbench.dbms.nuodb.NuoDBSequenceReader;
import workbench.dbms.oracle.OracleConstraintReader;
import workbench.dbms.oracle.OracleErrorInformationReader;
import workbench.dbms.oracle.OracleIndexReader;
import workbench.dbms.oracle.OracleProcedureReader;
import workbench.dbms.oracle.OracleSequenceReader;
import workbench.dbms.oracle.OracleSynonymReader;
import workbench.dbms.oracle.OracleTableGrantReader;
import workbench.dbms.oracle.OracleUniqueConstraintReader;
import workbench.dbms.oracle.OracleViewReader;
import workbench.dbms.postgres.PostgresConstraintReader;
import workbench.dbms.postgres.PostgresIndexReader;
import workbench.dbms.postgres.PostgresProcedureReader;
import workbench.dbms.postgres.PostgresSequenceReader;
import workbench.dbms.postgres.PostgresUniqueConstraintReader;
import workbench.dbms.postgres.PostgresViewReader;
import workbench.dbms.progress.OpenEdgeSequenceReader;
import workbench.dbms.progress.OpenEdgeSynonymReader;
import workbench.dbms.redshift.RedshiftTableGrantReader;
import workbench.dbms.redshift.RedshiftUDFReader;
import workbench.dbms.sqlanywhere.SqlAnywhereSequenceReader;
import workbench.dbms.sqlanywhere.SqlAnywhereTableGrantReader;
import workbench.dbms.sybase.SybaseConstraintReader;
import workbench.dbms.teradata.TeradataIndexReader;
import workbench.dbms.teradata.TeradataProcedureReader;
import workbench.dbms.vertica.VerticaSequenceReader;
import workbench.resource.Settings;

import static workbench.db.DBID.*;

/**
 * A factory to create instances of the various readers specific for a DBMS.
 *
 */
public class ReaderFactory
{
  public static ProcedureReader getProcedureReader(DbMetadata meta)
  {
    DBID dbid = DBID.fromID(meta.getDbId());
    switch (dbid)
    {
      case DB2_LUW:
      case DB2_ISERIES:
      case DB2_ZOS:
        return new Db2ProcedureReader(meta.getWbConnection(), meta.getDbId());
      case HSQLDB:
        return new HsqlProcedureReader(meta.getWbConnection());
      case Oracle:
        return new OracleProcedureReader(meta.getWbConnection());
      case Postgres:
      case Greenplum:
      case Yugabyte:
        return new PostgresProcedureReader(meta.getWbConnection());
      case Redshift:
        return new RedshiftUDFReader(meta.getWbConnection());
      case Firebird:
        return new FirebirdProcedureReader(meta.getWbConnection());
      case SQL_Server:
        boolean useJdbc = Settings.getInstance().getBoolProperty("workbench.db.mssql.usejdbcprocreader", false);
        if (!useJdbc)
        {
          return new SqlServerProcedureReader(meta.getWbConnection());
        }
      case MySQL:
      case MariaDB:
        return new MySqlProcedureReader(meta.getWbConnection());
      case Teradata:
        return new TeradataProcedureReader(meta.getWbConnection());
      case MonetDB:
        if (!Settings.getInstance().getBoolProperty("workbench.db.monetdb.procedurelist.usedriver"))
        {
          return new MonetDbProcedureReader(meta.getWbConnection());
        }
      case Informix:
        if (Settings.getInstance().getBoolProperty("workbench.db.informix_dynamic_server.procedurelist.usecustom", true))
        {
          return new InformixProcedureReader(meta.getWbConnection());
        }
      case HANA:
        return new HanaProcedureReader(meta.getWbConnection());
    }
    return new JdbcProcedureReader(meta.getWbConnection());
  }

  public static SequenceReader getSequenceReader(WbConnection con)
  {
    DbMetadata meta = con.getMetadata();
    DBID dbid = DBID.fromConnection(con);
    switch (dbid)
    {
      case Postgres:
      case Greenplum:
      case Redshift:
      case Yugabyte:
        return new PostgresSequenceReader(con);
      case Oracle:
        return new OracleSequenceReader(con);
      case HSQLDB:
        return new HsqlSequenceReader(con);
      case Derby:
        if (JdbcUtils.hasMinimumServerVersion(con, "10.6"))
        {
          return new DerbySequenceReader(con);
        }
      case H2:
        return new H2SequenceReader(con);
      case Firebird:
        return new FirebirdSequenceReader(con);
      case DB2_ISERIES:
      case DB2_LUW:
      case DB2_ZOS:
        return new Db2SequenceReader(con, meta.getDbId());
      case Cubrid:
        return new CubridSequenceReader(con);
      case Vertica:
        return new VerticaSequenceReader(con);
      case SQL_Server:
        return new SqlServerSequenceReader(con);
      case SQL_Anywhere:
        return new SqlAnywhereSequenceReader(con);
      case Informix:
        return new InformixSequenceReader(con);
      case Ingres:
        return new IngresSequenceReader(con);
      case MonetDB:
        return new MonetDbSequenceReader(con);
      case HANA:
        return new HanaSequenceReader(con);
      case OPENEDGE:
        return new OpenEdgeSequenceReader(con);
      case MariaDB:
        if (JdbcUtils.hasMinimumServerVersion(con, "10.3"))
        {
          return new MariaDBSequenceReader(con);
        }
      case DuckDB:
        return new DuckDBSequenceReader(con);
    }
    if (con.getDbId().equals("nuodb"))
    {
      return new NuoDBSequenceReader(con);
    }
    return null;
  }

  public static IndexReader getIndexReader(DbMetadata meta)
  {
    DBID dbid = DBID.fromID(meta.getDbId());
    switch (dbid)
    {
      case Oracle:
        return new OracleIndexReader(meta);
      case Postgres:
      case Greenplum:
      case Redshift:
      case Yugabyte:
        return new PostgresIndexReader(meta);
      case H2:
        return new H2IndexReader(meta);
      case HSQLDB:
        return new HsqlIndexReader(meta);
      case Firebird:
        if (JdbcUtils.hasMinimumServerVersion(meta.getWbConnection(), "2.5"))
        {
          return new FirebirdIndexReader(meta);
        }
      case MySQL:
      case MariaDB:
        return new MySQLIndexReader(meta);
      case SQL_Server:
        return new SqlServerIndexReader(meta);
      case DB2_LUW:
      case DB2_ISERIES:
        return new Db2IndexReader(meta);
      case Teradata:
        return new TeradataIndexReader(meta);
      case MonetDB:
        return new MonetDbIndexReader(meta);
    }
    return new JdbcIndexReader(meta);
  }

  public static ConstraintReader getConstraintReader(DbMetadata meta)
  {
    DBID dbid = DBID.fromID(meta.getDbId());
    switch (dbid)
    {
      case Postgres:
      case Greenplum:
      case Redshift:
      case Yugabyte:
        return new PostgresConstraintReader(meta.getWbConnection());
      case Oracle:
        return new OracleConstraintReader(meta.getDbId());
      case HSQLDB:
        return new HsqlConstraintReader(meta.getWbConnection());
      case SQL_Server:
        return new SqlServerConstraintReader(meta.getWbConnection());
      case Informix:
        return new InformixConstraintReader(meta.getWbConnection());
      case DB2_ISERIES:
      case DB2_LUW:
      case DB2_ZOS:
        return new Db2ConstraintReader(meta.getWbConnection());
      case Firebird:
        return new FirebirdConstraintReader();
      case H2:
        return new H2ConstraintReader(meta.getWbConnection());
      case Derby:
        return new DerbyConstraintReader();
      case MySQL:
        if (JdbcUtils.hasMinimumServerVersion(meta.getWbConnection(), "8.0.16"))
        {
          return new MySQLConstraintReader();
        }
      case MariaDB:
        if (JdbcUtils.hasMinimumServerVersion(meta.getWbConnection(), "10.2"))
        {
          return new MySQLConstraintReader();
        }
    }

    if (dbid.getId().startsWith("adaptive_server"))
    {
      return new SybaseConstraintReader(meta.getWbConnection());
    }
    if (dbid.getId().startsWith("firstsql"))
    {
      return new FirstSqlConstraintReader();
    }
    return ConstraintReader.NULL_READER;
  }


  public static UniqueConstraintReader getUniqueConstraintReader(WbConnection connection)
  {
    if (connection == null) return null;

    DBID dbid = DBID.fromConnection(connection);

    switch (dbid)
    {
      case Postgres:
      case Greenplum:
      case Redshift:
      case Yugabyte:
        return new PostgresUniqueConstraintReader();
      case Oracle:
        return new OracleUniqueConstraintReader();
      case DB2_LUW:
      case DB2_ZOS:
        return new DB2UniqueConstraintReader();
      case Informix:
        return new InformixUniqueConstraintReader();
      case SQL_Server:
        return new SqlServerUniqueConstraintReader();
      case HSQLDB:
        return new HsqlUniqueConstraintReader();
      case H2:
        return new H2UniqueConstraintReader();
    }
    return null;
  }

  public static ViewReader createViewReader(WbConnection con)
  {
    DBID dbid = DBID.fromConnection(con);
    boolean isCustomized = con.getDbSettings().isViewSourceRetrievalCustomized();

    switch (dbid)
    {
      case DB2_ISERIES:
        if (isCustomized)
        {
          return new DefaultViewReader(con);
        }
        return new Db2ViewReader(con);
      case Postgres:
      case Yugabyte:
        return new PostgresViewReader(con);
      case MySQL:
      case MariaDB:
        if (isCustomized)
        {
          return new DefaultViewReader(con);
        }
        return new MySQLViewReader(con);
      case Oracle:
        return new OracleViewReader(con);
      case SQL_Server:
        return new SqlServerViewReader(con);
      case HANA:
        return new HanaViewReader(con);
      case Clickhouse:
        if (isCustomized)
        {
          return new DefaultViewReader(con);
        }
        return new ClickhouseViewReader(con);
    }
    return new DefaultViewReader(con);
  }

  public static SynonymReader getSynonymReader(WbConnection conn)
  {
    DBID dbid = DBID.fromConnection(conn);
    switch (dbid)
    {
      case Oracle:
        return new OracleSynonymReader();
      case Derby:
        return new DerbySynonymReader();
      case SQL_Server:
        if (SqlServerSynonymReader.supportsSynonyms(conn))
        {
          return new SqlServerSynonymReader(conn.getMetadata());
        }
      case DB2_LUW:
      case DB2_ISERIES:
      case DB2_ZOS:
        return new Db2SynonymReader();
      case Ingres:
        return new IngresSynonymReader();
      case Informix:
        return new InformixSynonymReader();
      case HANA:
        return new HanaSynonymReader();
      case OPENEDGE:
        return new OpenEdgeSynonymReader();
      case HSQLDB:
        if (JdbcUtils.hasMinimumServerVersion(conn, "2.3.4"))
        {
          return new HsqlSynonymReader();
        }
    }
    return null;
  }

  public static TableGrantReader getTableGrantReader(WbConnection conn)
  {
    switch (DBID.fromConnection(conn))
    {
      case SQL_Anywhere:
        return new SqlAnywhereTableGrantReader();
      case Oracle:
        return new OracleTableGrantReader();
      case Redshift:
        return new RedshiftTableGrantReader();
    }
    return new TableGrantReader();
  }


  public static ErrorInformationReader getErrorInformationReader(WbConnection conn)
  {
    switch (DBID.fromConnection(conn))
    {
      case Oracle:
        return new OracleErrorInformationReader(conn);
    }
    return null;
  }
}
