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

import workbench.resource.ResourceMgr;

import workbench.gui.WbSwingUtilities;
import workbench.gui.sql.EditorPanel;

import workbench.util.StringUtil;

public class JumpToLineAction
  extends WbAction
{
  private final EditorPanel editor;

  public JumpToLineAction(EditorPanel panel)
  {
    super();
    initMenuDefinition("MnuTxtJumpToLineNr");
    setMenuItemName(ResourceMgr.MNU_TXT_EDIT);
    editor = panel;
  }

  @Override
  public void actionPerformed(ActionEvent evt)
  {
    String lineInput = WbSwingUtilities.getUserInputNumber(editor, ResourceMgr.getString("TxtJumpToLine"), null);
    if (StringUtil.isBlank(lineInput))
    {
      return;
    }

    int line = -1;
    try
    {
      line = Integer.valueOf(lineInput.trim()) - 1;
    }
    catch (NumberFormatException nfe)
    {
      return;
    }

    if (line > 0)
    {
      int pos = editor.getLineStartOffset(line);
      if (pos == -1)
      {
        pos = editor.getLineStartOffset(editor.getLineCount() - 1);
      }
      final int finalPos = pos;
      EventQueue.invokeLater(() -> { editor.setCaretPosition(finalPos); });
    }
  }

}
