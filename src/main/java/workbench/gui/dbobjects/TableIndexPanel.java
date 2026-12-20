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
package workbench.gui.dbobjects;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.JPanel;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;

import workbench.interfaces.DbData;
import workbench.interfaces.Reloadable;
import workbench.interfaces.Resettable;

import workbench.db.WbConnection;

import workbench.gui.actions.DeleteRowAction;
import workbench.gui.actions.IndexAlterAction;
import workbench.gui.actions.ReloadAction;
import workbench.gui.actions.WbAction;
import workbench.gui.components.FlatButton;
import workbench.gui.components.WbScrollPane;
import workbench.gui.components.WbTable;
import workbench.gui.components.WbToolbar;

public class TableIndexPanel
  extends JPanel
  implements Resettable, ListSelectionListener
{
  private final ReloadAction reloadIndex;
  private final WbTable indexList;
  private final WbToolbar toolbar;
  private final IndexAlterAction alterAction;
  private final FlatButton alterButton;
  private final DeleteRowAction deleteIndex;

  public TableIndexPanel(WbTable indexTable, Reloadable reloader)
  {
    super();
    this.setLayout(new BorderLayout());
    indexList = indexTable;
    indexList.getSelectionModel().addListSelectionListener(this);
    DbData db = new DbData()
    {
      @Override
      public int addRow()
      {
        return -1;
      }

      @Override
      public void deleteRow()
      {
        indexList.deleteRow();
      }

      @Override
      public void deleteRowWithDependencies()
      {
      }

      @Override
      public boolean startEdit()
      {
        return true;
      }

      @Override
      public int duplicateRow()
      {
        return -1;
      }

      @Override
      public void endEdit()
      {
      }
    };

    deleteIndex = new DeleteRowAction(db);
    deleteIndex.initMenuDefinition("MnuTxtDropIndex");

    WbScrollPane p = new WbScrollPane(indexTable);
    this.add(p, BorderLayout.CENTER);
    GridBagConstraints cc = new GridBagConstraints();
    JPanel toolPanel = new JPanel(new GridBagLayout());

    reloadIndex = new ReloadAction(reloader);
    reloadIndex.setEnabled(true);
    toolbar = new WbToolbar();

    cc.anchor = GridBagConstraints.LINE_START;
    cc.fill = GridBagConstraints.NONE;
    cc.gridx = 0;
    cc.weightx = 1.0;
    cc.insets = new Insets(0, 0, 0, 5);
    toolbar.add(reloadIndex);
    toolbar.addSeparator();
    toolbar.add(deleteIndex);

    toolPanel.add(toolbar, cc);

    cc.gridx ++;
    cc.weightx = 0;
    cc.fill = GridBagConstraints.NONE;
    cc.anchor = GridBagConstraints.EAST;
    cc.insets = new Insets(0, 15, 0, 0);
    alterAction = new IndexAlterAction(indexList, reloader);
    alterButton = new FlatButton(alterAction);
    alterButton.showMessageOnEnable("MsgApplyDDLHint");
    toolPanel.add(alterButton, cc);
    this.add(toolPanel, BorderLayout.NORTH);
  }

  public void setConnection(WbConnection conn)
  {
    alterAction.setConnection(conn);
  }

  @Override
  public void reset()
  {
    if (indexList != null)
    {
      indexList.reset();
    }
  }

  public void dispose()
  {
    WbAction.dispose(reloadIndex, alterAction);
    if (toolbar != null)
    {
      toolbar.removeAll();
    }
  }

  @Override
  public void valueChanged(ListSelectionEvent e)
  {

    if (e.getValueIsAdjusting()) return;
    if (e.getSource() == indexList.getSelectionModel())
    {
      deleteIndex.setEnabled(this.indexList.getSelectedRowCount() > 0);
    }
  }

}
