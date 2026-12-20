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
package workbench.gui.dbobjects.erd;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.db.ColumnIdentifier;
import workbench.db.DbMetadata;
import workbench.db.FKHandler;
import workbench.db.ObjectListDataStore;
import workbench.db.TableDefinition;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import workbench.storage.DataStore;

/**
 * Reads the tables, columns and foreign keys from the database and creates an {@link ErdModel}.
 *
 * The same metadata is used that is also displayed by the DbExplorer: {@link DbMetadata#getTableDefinition(TableIdentifier, boolean)}
 * for the columns and the {@link FKHandler} for the foreign keys.
 */
public class ErdModelBuilder
{
  // The column positions in the result of FKHandler.getImportedKeys(), which is the unchanged
  // result of DatabaseMetaData.getImportedKeys()
  private static final int COL_PK_CATALOG = 0;
  private static final int COL_PK_SCHEMA = 1;
  private static final int COL_PK_TABLE = 2;
  private static final int COL_PK_COLUMN = 3;
  private static final int COL_FK_COLUMN = 7;
  private static final int COL_KEY_SEQ = 8;
  private static final int COL_FK_NAME = 11;

  private final WbConnection connection;
  private final FKHandler fkHandler;
  private volatile boolean cancelled;
  private boolean includeReferencedTables = true;

  public ErdModelBuilder(WbConnection connection)
  {
    this.connection = connection;
    this.fkHandler = FKHandler.createInstance(connection);
  }

  /**
   * Controls if tables that are referenced by one of the requested tables but are not part of the
   * requested tables (e.g. because they are in a different schema) are added to the model as well.
   * Their foreign keys are not followed any further.
   */
  public void setIncludeReferencedTables(boolean flag)
  {
    this.includeReferencedTables = flag;
  }

  public void cancel()
  {
    this.cancelled = true;
    this.fkHandler.cancel();
  }

  public boolean isCancelled()
  {
    return cancelled;
  }

  /**
   * Returns all tables (no views) from the given schema, sorted by name.
   */
  public static List<TableIdentifier> retrieveTables(WbConnection con, String catalog, String schema)
    throws SQLException
  {
    DbMetadata meta = con.getMetadata();
    ObjectListDataStore ds = meta.getObjects(catalog, schema, new String[] { meta.getBaseTableTypeName() });
    List<TableIdentifier> result = new ArrayList<>(ds.getRowCount());
    for (int row=0; row < ds.getRowCount(); row++)
    {
      result.add(ds.getTableIdentifier(row));
    }
    result.sort(Comparator.comparing(TableIdentifier::getRawTableName, String.CASE_INSENSITIVE_ORDER));
    return result;
  }

  /**
   * Reads the definition of the passed tables and their foreign keys.
   *
   * @param tables  the tables that should be part of the diagram
   * @return the model, or null if the retrieval was cancelled
   */
  public ErdModel build(List<TableIdentifier> tables)
    throws SQLException
  {
    ErdModel model = new ErdModel();
    List<TableIdentifier> requested = new ArrayList<>(tables);
    requested.sort(Comparator.comparing(TableIdentifier::getRawTableName, String.CASE_INSENSITIVE_ORDER));

    // The requested tables might not contain a schema (or catalog). The key is therefore built from the
    // identifier that is returned by the metadata, because this is the same way the foreign keys identify
    // the referenced tables. Otherwise the same table could be added twice.
    Map<ErdTable, TableIdentifier> children = new LinkedHashMap<>();
    for (TableIdentifier tbl : requested)
    {
      if (cancelled) return null;
      // if the same table was requested twice, it is only processed once
      children.putIfAbsent(addTable(model, tbl, false), tbl);
    }

    for (Map.Entry<ErdTable, TableIdentifier> entry : children.entrySet())
    {
      if (cancelled) return null;
      readForeignKeys(model, entry.getValue(), entry.getKey());
    }
    return cancelled ? null : model;
  }

  private ErdTable addTable(ErdModel model, TableIdentifier tbl, boolean external)
    throws SQLException
  {
    TableDefinition def = connection.getMetadata().getTableDefinition(tbl, true);
    TableIdentifier resolved = def.getTable() == null ? tbl : def.getTable();
    String key = ErdTable.createKey(resolved.getRawCatalog(), resolved.getRawSchema(), resolved.getRawTableName());
    ErdTable existing = model.findTable(key);
    if (existing != null) return existing;

    ErdTable result = new ErdTable(key, tbl.getRawTableName(), resolved.getTableExpression(connection), external);
    for (ColumnIdentifier col : def.getColumns())
    {
      result.addColumn(new ErdColumn(col.getColumnName(), col.getDbmsType(), col.isPkColumn()));
    }
    model.addTable(result);
    return result;
  }

  private void readForeignKeys(ErdModel model, TableIdentifier tbl, ErdTable child)
    throws SQLException
  {
    DataStore keys = fkHandler.getImportedKeys(tbl);
    if (keys == null) return;

    Map<String, ErdRelation> relations = new LinkedHashMap<>();
    ErdRelation current = null;
    for (int row=0; row < keys.getRowCount(); row++)
    {
      if (cancelled) return;

      String pkCatalog = keys.getValueAsString(row, COL_PK_CATALOG);
      String pkSchema = keys.getValueAsString(row, COL_PK_SCHEMA);
      String pkTable = keys.getValueAsString(row, COL_PK_TABLE);
      String pkColumn = keys.getValueAsString(row, COL_PK_COLUMN);
      String fkColumn = keys.getValueAsString(row, COL_FK_COLUMN);
      String fkName = keys.getValueAsString(row, COL_FK_NAME);
      int keySeq = keys.getValueAsInt(row, COL_KEY_SEQ, 1);

      ErdTable parent = model.findTable(ErdTable.createKey(pkCatalog, pkSchema, pkTable));
      if (parent == null)
      {
        if (!includeReferencedTables) continue;
        try
        {
          parent = addTable(model, new TableIdentifier(pkCatalog, pkSchema, pkTable), true);
        }
        catch (SQLException ex)
        {
          LogMgr.logWarning(new CallerInfo(){}, "Could not read the definition of the referenced table " + pkTable, ex);
          continue;
        }
      }

      boolean hasName = fkName != null && !fkName.isEmpty();
      if (hasName)
      {
        String relKey = fkName + "|" + parent.getKey();
        current = relations.get(relKey);
        if (current == null)
        {
          current = new ErdRelation(fkName, child, parent);
          relations.put(relKey, current);
        }
      }
      else if (current == null || keySeq <= 1 || current.getParent() != parent)
      {
        // An unnamed foreign key: a new key starts whenever the sequence starts again
        current = new ErdRelation(null, child, parent);
        relations.put("#" + relations.size(), current);
      }
      current.addColumns(fkColumn, pkColumn);
    }

    for (ErdRelation rel : relations.values())
    {
      model.addRelation(rel);
    }
  }
}
