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
package workbench.gui.editor.actions;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;

import workbench.gui.editor.JEditTextArea;


public class NextPage
  extends EditorAction
{
  protected boolean select;

  public NextPage()
  {
    super("TxtEdNxtPage", KeyEvent.VK_PAGE_DOWN, 0);
  }

  public NextPage(String resourceKey, int key, int modifier)
  {
    super(resourceKey, key, modifier);
  }

  @Override
  public void actionPerformed(ActionEvent evt)
  {
    JEditTextArea textArea = getTextArea(evt);
    int lineCount = textArea.getLineCount();
    int firstLine = textArea.getFirstLine();
    int visibleLines = textArea.getVisibleLines();
    int line = textArea.getCaretLine();

    firstLine += visibleLines;

    if (firstLine >= lineCount - 1)
    {
      firstLine = Math.max(0, lineCount - visibleLines);
    }

    textArea.setFirstLine(firstLine);

    int caret = textArea.getLineStartOffset(Math.min(textArea.getLineCount() - 1, line + visibleLines));

    if (select)
    {
      textArea.select(textArea.getMarkPosition(), caret);
    }
    else
    {
      textArea.setCaretPosition(caret);
    }
  }
}
