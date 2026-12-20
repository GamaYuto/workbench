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
import java.awt.event.ActionListener;

import javax.swing.SwingUtilities;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;
import workbench.resource.ResourceMgr;

import workbench.db.DbObject;
import workbench.db.WbConnection;

import workbench.gui.MainWindow;
import workbench.gui.actions.WbAction;
import workbench.gui.dbobjects.EditorTabSelectMenu;
import workbench.gui.sql.PanelContentSender;
import workbench.gui.sql.PasteType;

import workbench.util.WbThread;


public class EditAction
  implements ActionListener
{
  private final DbTreePanel dbTree;

  public EditAction(DbTreePanel tree)
  {
    this.dbTree = tree;
  }

  @Override
  public void actionPerformed(ActionEvent e)
  {
    if (dbTree == null) return;
    ObjectTreeNode node = dbTree.getSelectedNode();

    if (node == null) return;

    final DbObject dbo = node.getDbObject();
    if (dbo == null) return;

    String command = e.getActionCommand();
    final int panelIndex = Integer.parseInt(command.substring(EditorTabSelectMenu.PANEL_CMD_PREFIX.length()));
    final boolean changeTabName = WbAction.isCtrlPressed(e);
    WbThread.startVirtualThread("DbTree source retrieval", () ->
    {
      retrieveAndShow(dbo, panelIndex, changeTabName);
    });
  }

  private void retrieveAndShow(DbObject dbo, final int index, boolean changeTabName)
  {
    final String source = retrieveSource(dbo);
    if (source == null) return;

    SwingUtilities.invokeLater(() ->
    {
      Window w = SwingUtilities.getWindowAncestor(dbTree);
      if (w instanceof MainWindow mainWindow)
      {
        PanelContentSender sender = new PanelContentSender(mainWindow, dbo.getObjectName());
        sender.sendContent(source, index, PasteType.overwrite, changeTabName);
      }
    });
  }

  private String retrieveSource(DbObject dbo)
  {
    WbConnection conn = dbTree.getConnection();
    if (conn == null) return null;

    if (conn.isBusy()) return null;
    if (dbo == null) return null;

    try
    {
      dbTree.getStatusBar().setStatusMessage(ResourceMgr.getString("MsgRetrieving"));
      try
      {
        // TODO: this needs to be done in the background
        CharSequence source = dbo.getSource(dbTree.getConnection());
        if (source == null) return null;
        return source.toString();
      }
      catch (Exception ex)
      {
        LogMgr.logError(new CallerInfo(){}, "Could not retrieve object source for: " + dbo.getObjectExpression(dbTree.getConnection()), ex);
      }
      return null;
    }
    finally
    {
      dbTree.getStatusBar().clearStatusMessage();
    }
  }
}
