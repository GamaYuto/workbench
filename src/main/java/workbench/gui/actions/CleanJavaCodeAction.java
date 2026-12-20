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
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.swing.KeyStroke;

import workbench.interfaces.TextContainer;
import workbench.resource.ResourceMgr;
import workbench.resource.Settings;

import workbench.util.SqlUtil;
import workbench.util.StringUtil;

/**
 * Action to convert Java code into a SQL statement.
 *
 */
public class CleanJavaCodeAction
  extends WbAction
{
  public static final String BLOCK_DELIMITER = "\"\"\"";
  protected TextContainer client;

  public CleanJavaCodeAction(TextContainer aClient)
  {
    super();
    this.client = aClient;
    this.initMenuDefinition("MnuTxtCleanJavaCode", KeyStroke.getKeyStroke(KeyEvent.VK_L, InputEvent.ALT_DOWN_MASK));
    this.setMenuItemName(ResourceMgr.MNU_TXT_SQL);
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    boolean selected = true;
    String code = this.client.getSelectedText();
    if (code == null || code.length() == 0)
    {
      code = this.client.getText();
      selected = false;
    }
    final String sql = cleanJavaString(code);
    if (sql != null && sql.length() > 0)
    {
      final boolean sel = selected;
      EventQueue.invokeLater(() ->
      {
        if (sel)
          client.setSelectedText(sql);
        else
          client.setText(sql);
      });
    }
  }

  public static String cleanJavaString(String input)
  {
    if (StringUtil.isEmpty(input)) return "";
    int blockStart = input.indexOf(BLOCK_DELIMITER);

    input = SqlUtil.trimSemicolon(input.trim());

    if (blockStart > -1 && input.startsWith(BLOCK_DELIMITER) && input.endsWith(BLOCK_DELIMITER))
    {
      return cleanJavaTextBlock(blockStart, input);
    }

    // a regex to find escaped newlines in the literal
    Pattern newline = Pattern.compile("\\\\n|\\\\r");
    String[] lines = StringUtil.PATTERN_CRLF.split(input);
    StringBuilder result = new StringBuilder(input.length());
    int count = lines.length;
    for (int i = 0; i < count; i++)
    {
      String l = lines[i];
      if (l == null) continue;
      if (l.trim().startsWith("//"))
      {
        l = l.replaceFirst("//", "--");
      }
      else
      {
        l = l.trim();
        int start = l.indexOf("\"");
        int end = l.lastIndexOf("\"");
        if (end == start) start = 1;
        if (end == 0) end = l.length() - 1;
        if (start > -1) start++;
        if (start > -1 && end > -1)
        {
          l = l.substring(start, end);
        }
      }
      Matcher m = newline.matcher(l);
      l = m.replaceAll("");
      l = StringUtil.replace(l, "\\\"", "\"");
      result.append(l);
      if (i < count - 1) result.append('\n');
    }
    return result.toString();
  }

  private static String cleanJavaTextBlock(int blockStart, String input)
  {
    String clean = input.substring(3, input.length() - 3);
    StringBuilder result = new StringBuilder(clean.length());

    String indent = " ".repeat(blockStart);

    List<String> lines = StringUtil.getLines(clean);
    for (String line : lines)
    {
      if (line.startsWith(indent))
      {
        line = line.substring(blockStart);
      }
      result.append(line);
      result.append(Settings.getInstance().getInternalEditorLineEnding());
    }
    return result.toString().trim();
  }

}
