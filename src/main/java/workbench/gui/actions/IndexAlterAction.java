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
package workbench.gui.actions;

import java.awt.EventQueue;
import java.awt.event.ActionEvent;
import java.util.Map;

import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;

import workbench.interfaces.Reloadable;
import workbench.resource.ResourceMgr;

import workbench.db.DbObjectChanger;
import workbench.db.GenericObjectDropper;
import workbench.db.IndexDefinition;
import workbench.db.WbConnection;

import workbench.gui.WbSwingUtilities;
import workbench.gui.components.DataStoreTableModel;
import workbench.gui.components.WbTable;
import workbench.gui.dbobjects.RunScriptPanel;

import workbench.storage.DataStore;

import workbench.util.SqlUtil;
import workbench.util.StringUtil;

import static workbench.db.IndexReader.*;

public class IndexAlterAction
  extends WbAction
  implements TableModelListener
{
  private final WbTable indexList;
  private final Reloadable reloader;
  private WbConnection dbConnection;
  private DbObjectChanger changer;
  private boolean alterSupported;

  public IndexAlterAction(WbTable indexList, Reloadable reloader)
  {
    this.indexList = indexList;
    this.reloader = reloader;
    this.indexList.addTableModelListener(this);
    this.initMenuDefinition("MnuTxtRunAlter");
    setEnabled(false);
  }

  public boolean isSupported()
  {
    return alterSupported;
  }

  public void setConnection(WbConnection dbConnection)
  {
    this.dbConnection = dbConnection;
    this.changer = new DbObjectChanger(dbConnection);
    this.alterSupported = changer.supportsComment(IndexDefinition.TYPE_INDEX)
                          || changer.supportsRename(IndexDefinition.TYPE_INDEX)
                          || changer.supportsTablespaceChange(IndexDefinition.TYPE_INDEX);
  }

  @Override
  public void tableChanged(TableModelEvent e)
  {
    if (indexList.isReadOnly()) return;
    DataStoreTableModel model = (DataStoreTableModel)e.getSource();
    DataStore ds = model.getDataStore();
    if (ds.hasDeletedRows())
    {
      setEnabled(true);
    }
    else if (alterSupported)
    {
      setEnabled(ds.isModified());
    }
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    if (this.indexList == null) return;
    this.indexList.stopEditing();

    if (!alterSupported && indexList.getDataStore().getDeletedRowCount() == 0)
    {
      String msg = ResourceMgr.getString("MsgNoAlterAvailable");
      WbSwingUtilities.showMessage(indexList, msg);
      return;
    }

    String alterScript = getScript();
    if (StringUtil.isBlank(alterScript))
    {
      return;
    }

    final RunScriptPanel panel = new RunScriptPanel(dbConnection, alterScript);
    panel.openWindow(indexList, ResourceMgr.getString("TxtAlterTable"));

    if (panel.wasRun() && panel.isSuccess() && reloader != null)
    {
      EventQueue.invokeLater(reloader::reload);
    }
  }

  private String getScript()
  {
    DataStore ds = indexList.getDataStore();
    GenericObjectDropper dropper = new GenericObjectDropper(dbConnection);

    StringBuilder result = new StringBuilder(200);

    for (int row = 0; row < ds.getRowCount(); row++)
    {
      if (ds.isRowModified(row))
      {
        IndexDefinition oldIndex = getOldIndex(row);
        IndexDefinition newIndex = getNewIndex(row);
        String sql = changer.getAlterScript(Map.of(oldIndex, newIndex));
        if (StringUtil.isNotBlank(sql))
        {
          result.append(sql);
          result.append("\n");
        }
      }
    }

    for (int row=0; row < ds.getDeletedRowCount(); row++)
    {
      IndexDefinition deleted = ds.getDeletedRow(row).getUserObject(IndexDefinition.class);
      CharSequence drop = dropper.getDropForObject(deleted, true);
      if (StringUtil.isNotBlank(drop))
      {
        result.append(drop);
        if (!SqlUtil.endsWithSemicolon(drop))
        {
          result.append(";");
        }
        result.append("\n");
      }
    }
    return result.toString();
  }

  private IndexDefinition getOldIndex(int row)
  {
    DataStore ds = indexList.getDataStore();
    String name = (String)ds.getOriginalValue(row, COL_NAME_INDEX_NAME);
    IndexDefinition idx = ds.getUserObject(row, IndexDefinition.class);
    IndexDefinition result = new IndexDefinition(idx.getBaseTable(), name);
    result.setSchema(idx.getSchema());
    int remarksIndex = ds.getColumnIndex(COL_NAME_REMARKS);
    if (remarksIndex > -1)
    {
      result.setComment((String)ds.getOriginalValue(row, remarksIndex));
    }
    int tbsIndex = ds.getColumnIndex(COL_NAME_TABLESPACE);
    if (tbsIndex > -1)
    {
      result.setTablespace((String)ds.getOriginalValue(row, tbsIndex));
    }
    return result;
  }

  private IndexDefinition getNewIndex(int row)
  {
    DataStore ds = indexList.getDataStore();
    String name = ds.getValueAsString(row, COL_NAME_INDEX_NAME);
    IndexDefinition idx = ds.getUserObject(row, IndexDefinition.class);
    IndexDefinition result = new IndexDefinition(idx.getBaseTable(), name);
    result.setSchema(idx.getSchema());
    int remarksIndex = ds.getColumnIndex(COL_NAME_REMARKS);
    if (remarksIndex > -1)
    {
      result.setComment(ds.getValueAsString(row, remarksIndex));
    }
    int tbsIndex = ds.getColumnIndex(COL_NAME_TABLESPACE);
    if (tbsIndex > -1)
    {
      result.setTablespace(ds.getValueAsString(row, tbsIndex));
    }
    return result;
  }

  @Override
  public boolean useInToolbar()
  {
    return false;
  }

  @Override
  public void dispose()
  {
    if (indexList != null)
    {
      indexList.removeTableModelListener(this);
    }
  }

}
