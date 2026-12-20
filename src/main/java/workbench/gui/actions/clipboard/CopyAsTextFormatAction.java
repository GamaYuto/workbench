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

import workbench.db.exporter.ExportType;

import workbench.gui.actions.WbAction;
import workbench.gui.components.ClipBoardCopier;
import workbench.gui.components.WbTable;

/**
 * Base class for the actions that copy the data of a table to the clipboard as JSON or Markdown.
 *
 * If the Ctrl key is pressed while the menu item is selected with the mouse,
 * the user can select the columns that should be copied.
 *
 * @see workbench.gui.components.ClipBoardCopier#copyAsText(ExportType, boolean, boolean)
 */
public abstract class CopyAsTextFormatAction
  extends WbAction
{
  private final WbTable client;
  private final ExportType type;
  private final boolean selectedOnly;

  protected CopyAsTextFormatAction(WbTable table, ExportType type, boolean selectedOnly)
  {
    super();
    this.client = table;
    this.type = type;
    this.selectedOnly = selectedOnly;
  }

  @Override
  public boolean hasCtrlModifier()
  {
    return true;
  }

  @Override
  public boolean hasShiftModifier()
  {
    return true;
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
    copier.copyAsText(type, selectedOnly, selectColumns);
  }
}
