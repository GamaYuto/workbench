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
package workbench.gui.actions.clipboard;

import java.awt.event.ActionEvent;

import workbench.resource.ResourceMgr;

import workbench.db.exporter.ExportType;

import workbench.gui.actions.WbAction;
import workbench.gui.components.ClipBoardCopier;
import workbench.gui.components.WbTable;

/**
 * Action to copy the selected content of the data as SQL UPDATE statements into the clipboard.
 *
 * @see workbench.gui.components.ClipBoardCopier
 */
public class CopySelectedAsSqlUpdateAction
  extends WbAction
{
  private final WbTable client;

  public CopySelectedAsSqlUpdateAction(WbTable aClient)
  {
    super();
    this.client = aClient;
    this.initMenuDefinition("MnuTxtCopySelectedAsSqlUpdate", null);
    this.setMenuItemName(ResourceMgr.MNU_TXT_COPY_SELECTED);
    this.setEnabled(false);
  }

  @Override
  public boolean hasCtrlModifier()
  {
    return true;
  }

  @Override
  public boolean hasShiftModifier()
  {
    return false;
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    ClipBoardCopier copier = new ClipBoardCopier(this.client);
    boolean selectColumns = false;
    if (invokedByMouse(e))
    {
      selectColumns = isCtrlPressed(e);
    }
    copier.copyAsSql(ExportType.SQL_UPDATE, true, selectColumns);
  }
}
