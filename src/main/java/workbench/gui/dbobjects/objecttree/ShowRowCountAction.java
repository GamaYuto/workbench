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

import java.awt.event.ActionEvent;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collections;
import java.util.List;

import workbench.interfaces.Interruptable;
import workbench.interfaces.StatusBar;
import workbench.log.CallerInfo;
import workbench.log.LogMgr;
import workbench.resource.ResourceMgr;

import workbench.db.DbObject;
import workbench.db.JdbcUtils;
import workbench.db.TableIdentifier;
import workbench.db.TablePartition;
import workbench.db.TableSelectBuilder;
import workbench.db.WbConnection;

import workbench.gui.WbSwingUtilities;
import workbench.gui.actions.WbAction;
import workbench.gui.dbobjects.DbObjectList;

import workbench.util.CollectionUtil;
import workbench.util.WbThread;

public class ShowRowCountAction
  extends WbAction
  implements Interruptable
{
  private final DbObjectList source;
  private final StatusBar statusBar;
  private boolean cancelCount;
  private Statement currentStatement;
  private final RowCountDisplay display;

  public ShowRowCountAction(DbObjectList client, RowCountDisplay countDisplay, StatusBar status)
  {
    super();
    initMenuDefinition("MnuTxtShowRowCounts");
    source = client;
    display = countDisplay;
    statusBar = status;
    setEnabled(getSelectedTables().size() > 0);
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    countRows();
  }

  private void countRows()
  {
    if (!WbSwingUtilities.isConnectionIdle(source.getComponent(), source.getConnection()))
    {
      return;
    }

    List<DbObject> tables = getSelectedTables();
    if (CollectionUtil.isEmpty(tables))
    {
      return;
    }

    WbThread.startVirtualThread("RowCount Thread", this::doCount);
  }

  private List<DbObject> getSelectedTables()
  {
    if (source == null)
    {
      return Collections.emptyList();
    }
    return source.getSelectedObjectsWithData();
  }

  private void doCount()
  {
    List<DbObject> tables = getSelectedTables();
    if (tables.isEmpty()) return;
    WbConnection conn = source.getConnection();

    TableSelectBuilder builder = new TableSelectBuilder(conn, TableSelectBuilder.ROWCOUNT_TEMPLATE_NAME, TableSelectBuilder.TABLEDATA_TEMPLATE_NAME);

    boolean useSavepoint = conn.getDbSettings().useSavePointForDML();

    final CallerInfo ci = new CallerInfo(){};
    ResultSet rs = null;
    int count = tables.size();

    display.rowCountStarting();

    try
    {
      conn.setBusy(true);
      WbSwingUtilities.showWaitCursor(source.getComponent());
      currentStatement = conn.createStatementForQuery();

      int nr = 1;
      for (DbObject dbo : tables)
      {
        TableIdentifier table = null;
        String tableExpression = null;
        if (dbo instanceof TableIdentifier tbl)
        {
          table = tbl;
        }
        else if (dbo instanceof TablePartition part && part.isSelectable())
        {
          table = part.getSelectableObject();
          tableExpression = part.getSelectExpression(conn);
        }

        if (table == null && tableExpression == null) continue;

        if (statusBar != null)
        {
          String msg = ResourceMgr.getFormattedString("MsgProcessing", dbo.getObjectName(), nr++, count);
          statusBar.setStatusMessage(msg);
        }

        String sql = null;
        if (tableExpression != null)
        {
          sql = "select count(*) from " + tableExpression;
        }
        else
        {
          sql = builder.getSelectForCount(table);
        }

        LogMgr.logDebug(ci, "Retrieving rowcount using: " + sql);

        rs = JdbcUtils.runQuery(conn, currentStatement, sql, useSavepoint);

        if (rs != null && rs.next())
        {
          long rowCount = rs.getLong(1);
          display.showRowCount(dbo, rowCount);
        }

        JdbcUtils.closeResult(rs);
        if (cancelCount) break;
      }
    }
    catch (Exception ex)
    {
      LogMgr.logError(ci, "Error counting rows: ", ex);
    }
    finally
    {
      JdbcUtils.closeAll(rs, currentStatement);
      if (conn.selectStartsTransaction())
      {
        conn.endReadOnlyTransaction(new CallerInfo(){});
      }
      currentStatement = null;
      conn.setBusy(false);
      if (statusBar != null)
      {
        statusBar.clearStatusMessage();
      }
      display.rowCountDone(count);
      WbSwingUtilities.showDefaultCursor(source.getComponent());
    }
  }

  @Override
  public void cancelExecution()
  {
    cancelCount = true;
    if (currentStatement != null)
    {
      final CallerInfo ci = new CallerInfo(){};
      LogMgr.logDebug(ci, "Trying to cancel the current statement");
      try
      {
        currentStatement.cancel();
      }
      catch (SQLException sql)
      {
        LogMgr.logWarning(ci, "Could not cancel statement", sql);
      }
    }

  }

  @Override
  public boolean confirmCancel()
  {
    return true;
  }

}
