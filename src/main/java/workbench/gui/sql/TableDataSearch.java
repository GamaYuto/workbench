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
package workbench.gui.sql;

import java.util.ArrayList;
import java.util.List;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.db.ColumnIdentifier;
import workbench.db.TableDataQuery;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import workbench.gui.PanelReloader;
import workbench.gui.components.ColumnFilterRow;

import workbench.storage.DataStore;
import workbench.storage.ResultInfo;

/**
 * Searches the texts entered in the filter boxes of a table's data in the database.
 *
 * The statement that created the result is replaced by a statement with a WHERE condition
 * and the result is retrieved again. This way rows are found that are not part of the rows that were retrieved before
 * (e.g. because the number of rows was limited).
 *
 * @see TableDataQuery
 * @see ColumnFilterRow
 */
class TableDataSearch
  implements ColumnFilterRow.ServerSearch
{
  private final PanelReloader reloader;
  private final DwPanel panel;
  private final String tableExpression;
  private boolean problemLogged;

  TableDataSearch(PanelReloader reloader, DwPanel panel, String tableExpression)
  {
    this.reloader = reloader;
    this.panel = panel;
    this.tableExpression = tableExpression;
  }

  @Override
  public Result search(List<String> columnNames, List<String> texts)
  {
    DataStore ds = panel.getDataStore();
    if (ds == null) return Result.NOT_NEEDED;

    WbConnection con = ds.getOriginalConnection();
    if (con == null || con.isClosed()) return Result.NOT_NEEDED;

    TableIdentifier table = getTable(con);
    if (table == null) return Result.NOT_NEEDED;

    ResultInfo info = ds.getResultInfo();
    List<ColumnIdentifier> columns = new ArrayList<>(info.getColumnCount());
    for (int i=0; i < info.getColumnCount(); i++)
    {
      columns.add(info.getColumn(i));
    }

    String where = TableDataQuery.buildWhere(con, columns, columnNames, texts);
    String sql = TableDataQuery.buildSql(con, table, columns, panel.getMaxRows(), where);
    if (sql == null) return Result.NOT_NEEDED;

    // The rows that are displayed are already the result of this condition
    if (normalize(sql).equals(normalize(ds.getGeneratingSql()))) return Result.NOT_NEEDED;

    if (!reloader.canReload()) return Result.BUSY;

    LogMgr.logDebug(new CallerInfo(){}, "Searching in the database using:\n" + sql);
    ds.setGeneratingSql(sql);
    reloader.startReloadPanel(panel);
    return Result.STARTED;
  }

  private TableIdentifier getTable(WbConnection con)
  {
    TableIdentifier table = new TableIdentifier(tableExpression, con);

    // Make sure that the table is the one that was used to create the statement
    if (tableExpression.equalsIgnoreCase(table.getFullyQualifiedName(con))) return table;

    if (!problemLogged)
    {
      LogMgr.logWarning(new CallerInfo(){}, "The table " + tableExpression + " could not be identified. The filter boxes will not search in the database");
      problemLogged = true;
    }
    return null;
  }

  private static String normalize(String sql)
  {
    if (sql == null) return "";
    String result = sql.replaceAll("\\s+", "").toLowerCase();
    while (result.endsWith(";"))
    {
      result = result.substring(0, result.length() - 1);
    }
    return result;
  }
}
