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
package workbench.gui.dbobjects.objecttree;

import java.awt.Window;
import java.awt.event.ActionEvent;
import java.util.Collections;
import java.util.List;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import workbench.interfaces.ResultReceiver;
import workbench.resource.ResourceMgr;

import workbench.db.ColumnIdentifier;
import workbench.db.TableDefinition;
import workbench.db.TableDataQuery;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import workbench.gui.MainWindow;
import workbench.gui.WbSwingUtilities;
import workbench.gui.actions.WbAction;
import workbench.gui.sql.PanelContentSender;

/**
 * Retrieve the data of the table that is selected in the DbTree and display it in a new SQL tab.
 *
 * The user is asked if only the first rows or all rows should be retrieved.
 * The result is displayed with the filter boxes below the column headers.
 *
 * @see workbench.gui.components.ColumnFilterRow
 */
public class ShowTableDataAction
  extends WbAction
{
  static final int ANSWER_CANCEL = -1;
  static final int ANSWER_ALL_ROWS = 0;

  private final DbTreePanel dbTree;

  public ShowTableDataAction(DbTreePanel tree)
  {
    super();
    this.dbTree = tree;
    initMenuDefinition("MnuTxtShowTableDataNow");
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    Window window = SwingUtilities.getWindowAncestor(dbTree);
    if (!(window instanceof MainWindow mainWindow)) return;

    WbConnection conn = dbTree.getConnection();
    TableIdentifier table = dbTree.getObjectTable();
    if (conn == null || table == null) return;
    if (!WbSwingUtilities.isConnectionIdle(dbTree, conn)) return;

    int maxRows = askForMaxRows(mainWindow, table);
    if (maxRows == ANSWER_CANCEL) return;

    List<ColumnIdentifier> columns = Collections.emptyList();
    if (DbTreeSettings.useColumnListForTableDataDisplay(conn.getDbId()))
    {
      TableDefinition def = dbTree.getCurrentTableDefinition();
      if (def != null)
      {
        columns = def.getColumns();
      }
    }

    String sql = TableDataQuery.buildSql(conn, table, columns, maxRows, null);
    if (sql == null) return;

    // The "max rows" setting of the new tab is also set, because the limit can only be part of the SQL
    // for those DBMS that have a LIMIT expression defined.
    PanelContentSender sender = new PanelContentSender(mainWindow, table.getTableName());
    sender.showResult(sql, "", PanelContentSender.NEW_PANEL, ResultReceiver.ShowType.replaceText, Math.max(maxRows, 0));
  }

  /**
   * Ask the user how many rows should be retrieved.
   *
   * @return the number of rows, {@link #ANSWER_ALL_ROWS} for "all rows" or {@link #ANSWER_CANCEL} if the dialog was cancelled.
   */
  private int askForMaxRows(Window parent, TableIdentifier table)
  {
    int limit = DbTreeSettings.getTableDataMaxRows();
    String[] options = new String[]
    {
      ResourceMgr.getFormattedString("LblTableDataFirstRows", Integer.toString(limit)),
      ResourceMgr.getString("LblTableDataAllRows"),
      ResourceMgr.getPlainString("LblCancel")
    };

    String message = ResourceMgr.getFormattedString("MsgTableDataAsk", table.getTableName());
    int choice = JOptionPane.showOptionDialog(parent, message, ResourceMgr.TXT_PRODUCT_NAME,
                                              JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE,
                                              null, options, options[0]);
    switch (choice)
    {
      case 0:
        return limit;
      case 1:
        return ANSWER_ALL_ROWS;
      default:
        return ANSWER_CANCEL;
    }
  }
}
