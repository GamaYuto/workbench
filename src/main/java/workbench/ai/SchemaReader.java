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
package workbench.ai;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.db.ColumnIdentifier;
import workbench.db.DbMetadata;
import workbench.db.DBID;
import workbench.db.ObjectListDataStore;
import workbench.db.TableDefinition;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import workbench.gui.dbobjects.erd.ErdColumn;
import workbench.gui.dbobjects.erd.ErdModel;
import workbench.gui.dbobjects.erd.ErdModelBuilder;
import workbench.gui.dbobjects.erd.ErdTable;

import workbench.util.SqlUtil;
import workbench.util.StringUtil;

/**
 * Reads the structure of tables and views from the database.
 * <br/>
 * It uses the same metadata that the DbExplorer displays and that is used for the entity relationship diagram
 * ({@link ErdModelBuilder}). Only the definition of the objects is read, never their data.
 */
public class SchemaReader
{
  /** The most seconds the query for the names of all columns may take. */
  static final int COLUMN_QUERY_TIMEOUT_SECONDS = 30;

  private final WbConnection connection;
  private volatile ErdModelBuilder currentBuilder;
  private volatile boolean cancelled;
  private volatile Statement currentStatement;

  public SchemaReader(WbConnection connection)
  {
    this.connection = connection;
  }

  public WbConnection getConnection()
  {
    return connection;
  }

  /**
   * Cancels the retrieval that is currently running.
   */
  public void cancel()
  {
    cancelled = true;
    ErdModelBuilder builder = currentBuilder;
    if (builder != null) builder.cancel();
    Statement stmt = currentStatement;
    if (stmt != null)
    {
      try
      {
        stmt.cancel();
      }
      catch (Exception ex)
      {
        LogMgr.logDebug(new CallerInfo(){}, "Could not cancel the query", ex);
      }
    }
  }

  public boolean isCancelled()
  {
    return cancelled;
  }

  /**
   * Forgets an earlier cancel, so that the reader can be used for the next request.
   */
  public void resetCancel()
  {
    cancelled = false;
  }

  /**
   * Returns the names of all tables (no views) of the given schema, sorted by name.
   */
  public List<TableIdentifier> listTables(String catalog, String schema)
    throws SQLException
  {
    return ErdModelBuilder.retrieveTables(connection, catalog, schema);
  }

  /**
   * Returns the names of all views of the given schema, sorted by name.
   */
  public List<TableIdentifier> listViews(String catalog, String schema)
    throws SQLException
  {
    DbMetadata meta = connection.getMetadata();
    ObjectListDataStore ds = meta.getObjects(catalog, schema, new String[] { meta.getViewTypeName() });
    List<TableIdentifier> result = new ArrayList<>(ds.getRowCount());
    for (int row=0; row < ds.getRowCount(); row++)
    {
      result.add(ds.getTableIdentifier(row));
    }
    result.sort(Comparator.comparing(TableIdentifier::getRawTableName, String.CASE_INSENSITIVE_ORDER));
    return result;
  }

  /**
   * Reads the names of the columns of all tables and views of the schema with one single query on the catalog
   * of the DBMS.
   * <br/>
   * This is used to give the AI a first impression of what the tables contain, when a schema is too large to
   * describe all tables completely. The JDBC call <tt>getColumns()</tt> is not used for this: for a whole schema
   * some drivers take minutes (and block the connection while they do), a query on the catalog takes a moment.
   * The query has a time limit and can be cancelled. For a DBMS that is not known here nothing is read.
   *
   * @return the names of the columns in the order of the table, by the name of the table. Empty if the DBMS
   *         is not supported or the schema has no tables.
   */
  public Map<String, List<String>> readColumnNames(String catalog, String schema)
    throws SQLException
  {
    String sql = columnCatalogSql(connection.getDbId());
    if (sql == null) return new LinkedHashMap<>();

    // MySQL and MariaDB have no schemas, the catalog is what is used instead
    boolean useCatalog = DBID.MySQL.isDB(connection) || DBID.MariaDB.isDB(connection);
    String scope = SqlUtil.removeObjectQuotes(useCatalog ? catalog : schema);
    if (StringUtil.isBlank(scope)) return new LinkedHashMap<>();

    Map<String, List<String>> result = new LinkedHashMap<>();
    try (PreparedStatement stmt = connection.getSqlConnection().prepareStatement(sql))
    {
      currentStatement = stmt;
      stmt.setQueryTimeout(COLUMN_QUERY_TIMEOUT_SECONDS);
      stmt.setString(1, scope);
      try (ResultSet rs = stmt.executeQuery())
      {
        while (rs.next() && !cancelled)
        {
          String table = rs.getString(1);
          String column = rs.getString(2);
          if (table == null || column == null) continue;
          result.computeIfAbsent(table.trim(), t -> new ArrayList<>()).add(column.trim());
        }
      }
    }
    finally
    {
      currentStatement = null;
    }
    return result;
  }

  /**
   * The query that returns the table, the column and the position of all columns of a schema (the schema is the
   * only parameter), or null if it is not known for the DBMS.
   */
  static String columnCatalogSql(String dbId)
  {
    if (DBID.Informix.isDB(dbId))
    {
      return "select t.tabname, c.colname, c.colno " +
             "from systables t join syscolumns c on c.tabid = t.tabid " +
             "where t.tabid >= 100 and t.tabtype in ('T', 'V') and t.owner = ? " +
             "order by 1, 3";
    }
    if (DBID.Oracle.isDB(dbId))
    {
      return "select table_name, column_name, column_id from all_tab_columns where owner = ? order by 1, 3";
    }
    if (DBID.Postgres.isDB(dbId) || DBID.SQL_Server.isDB(dbId) || DBID.MySQL.isDB(dbId) ||
        DBID.MariaDB.isDB(dbId) || DBID.H2.isDB(dbId))
    {
      return "select table_name, column_name, ordinal_position from information_schema.columns where table_schema = ? order by 1, 3";
    }
    return null;
  }

  /**
   * Reads the columns and foreign keys of the given tables.
   * <br/>
   * Tables that are referenced by one of the given tables are added as well, so that
   * the relations can always be described completely.
   *
   * @return the model, or null if the retrieval was cancelled
   */
  public ErdModel readTables(List<TableIdentifier> tables)
    throws SQLException
  {
    ErdModelBuilder builder = new ErdModelBuilder(connection);
    builder.setIncludeReferencedTables(true);
    currentBuilder = builder;
    try
    {
      return cancelled ? null : builder.build(tables);
    }
    finally
    {
      currentBuilder = null;
    }
  }

  /**
   * Reads the columns of the given views. A view that can not be read is skipped.
   */
  public List<ErdTable> readViews(List<TableIdentifier> views)
  {
    List<ErdTable> result = new ArrayList<>(views.size());
    DbMetadata meta = connection.getMetadata();
    for (TableIdentifier view : views)
    {
      if (cancelled) break;
      try
      {
        TableDefinition def = meta.getTableDefinition(view, false);
        TableIdentifier resolved = def.getTable() == null ? view : def.getTable();
        String key = ErdTable.createKey(resolved.getRawCatalog(), resolved.getRawSchema(), resolved.getRawTableName());
        ErdTable table = new ErdTable(key, view.getRawTableName(), resolved.getTableExpression(connection), false);
        for (ColumnIdentifier col : def.getColumns())
        {
          table.addColumn(new ErdColumn(col.getColumnName(), col.getDbmsType(), false));
        }
        result.add(table);
      }
      catch (SQLException ex)
      {
        LogMgr.logWarning(new CallerInfo(){}, "Could not read the definition of the view " + view.getRawTableName(), ex);
      }
    }
    return result;
  }
}
