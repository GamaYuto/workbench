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

import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.io.BufferedReader;
import java.io.StringReader;

import javax.swing.KeyStroke;

import workbench.interfaces.TextContainer;
import workbench.log.CallerInfo;
import workbench.log.LogMgr;
import workbench.resource.ResourceMgr;
import workbench.resource.Settings;

import workbench.gui.actions.WbAction;

import workbench.util.FileUtil;
import workbench.util.QuoteEscapeType;
import workbench.util.SqlUtil;
import workbench.util.StringUtil;

import static workbench.gui.actions.CleanJavaCodeAction.*;
import static workbench.gui.actions.WbAction.*;

/**
 * Action to create a piece of Java code that declares the currently
 * selected SQL statement as a variable.
 *
 */
public class CreateSnippetAction
  extends WbAction
{
  private final TextContainer client;

  public CreateSnippetAction(TextContainer aClient)
  {
    super();
    this.client = aClient;
    this.initMenuDefinition("MnuTxtCreateSnippet", KeyStroke.getKeyStroke(KeyEvent.VK_O, InputEvent.ALT_DOWN_MASK));
    this.setMenuItemName(ResourceMgr.MNU_TXT_SQL);
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    String sql = this.client.getSelectedText();
    if (sql == null)
    {
      sql = this.client.getText();
    }
    boolean removeSemicolon = true;
    if (invokedByMouse(e) && isCtrlPressed(e))
    {
      removeSemicolon = false;
    }
    String code = makeJavaString(sql, removeSemicolon);
    Clipboard clp = Toolkit.getDefaultToolkit().getSystemClipboard();
    StringSelection sel = new StringSelection(code);
    clp.setContents(sel, sel);
  }

  public static String makeJavaString(String text, boolean removeSemicolon)
  {
    boolean useJavaTextBlock = Settings.getInstance().getBoolProperty("workbench.clipcreate.javatextblock", false);
    return makeJavaString(text, removeSemicolon, useJavaTextBlock);
  }

  public static String makeJavaString(String text, boolean removeSemicolon, boolean useJavaTextBlock)
  {
    if (text == null) return "";

    String prefix = Settings.getInstance().getProperty("workbench.clipcreate.codeprefix", "String sql = ");
    String concat = Settings.getInstance().getProperty("workbench.clipcreate.concat", "+");
    String suffix = StringUtil.trimQuotes(Settings.getInstance().getProperty("workbench.clipcreate.codeend", ";"));
    String quoteChar = StringUtil.trimQuotes(Settings.getInstance().getProperty("workbench.clipcreate.quotechar", "\""));
    QuoteEscapeType escapeType = Settings.getInstance().getEnumProperty("workbench.clipcreate.escape", QuoteEscapeType.escape);

    int indentSize = Settings.getInstance().getIntProperty("workbench.clipcreate.indent", -1);
    boolean includeNewLine = Settings.getInstance().getBoolProperty("workbench.clipcreate.includenewline", true);
    boolean newLineAfterPrefix = useJavaTextBlock || Settings.getInstance().getBoolProperty("workbench.clipcreate.startnewline", false);

    StringBuilder result = new StringBuilder(text.length() + prefix.length() + 10);
    result.append(prefix);

    boolean first = true;

    if (newLineAfterPrefix)
    {
      result.append('\n');
      first = false;
    }
    else if (prefix.endsWith("="))
    {
      result.append(" ");
    }

    if (indentSize <= 0)
    {
      if (useJavaTextBlock)
      {
        indentSize = 4;
      }
      else
      {
        indentSize = result.length();
      }
    }

    StringBuilder indent = new StringBuilder(indentSize);
    for (int i = 0; i < indentSize; i++)
    {
      indent.append(' ');
    }

    if (useJavaTextBlock)
    {
      result.append(indent);
      result.append(BLOCK_DELIMITER);
      result.append('\n');
    }

    BufferedReader reader = new BufferedReader(new StringReader(text));
    try
    {
      String line = reader.readLine();
      while (line != null)
      {
        if (!useJavaTextBlock)
        {
          if (escapeType == QuoteEscapeType.duplicate)
          {
            line = StringUtil.replace(line, quoteChar, quoteChar + quoteChar);
          }
          else if (escapeType == QuoteEscapeType.escape)
          {
            line = StringUtil.replace(line, "\"", "\\" + quoteChar);
          }
        }

        if (useJavaTextBlock || !first)
        {
          result.append(indent);
        }
        else
        {
          first = false;
        }

        if (!useJavaTextBlock)
        {
          result.append(quoteChar);
        }

        if (removeSemicolon)
        {
          line = SqlUtil.trimSemicolon(line);
        }
        result.append(line);

        line = reader.readLine();
        if (line != null)
        {
          if (includeNewLine)
          {
            if (!useJavaTextBlock)
            {
              result.append(" \\n");
              result.append(quoteChar);
            }
          }
          else
          {
            result.append(' ');
            if (!useJavaTextBlock) result.append(quoteChar);
          }
          if (useJavaTextBlock)
          {
            result.append('\n');
          }
          else
          {
            result.append(' ').append(concat).append('\n');
          }
        }
        else if (!useJavaTextBlock)
        {
          result.append(quoteChar);
        }
      }
      result.append(suffix);
    }
    catch (Exception e)
    {
      result.append("(Error when creating Java code, see logfile for details)");
      LogMgr.logError(new CallerInfo(){}, "Error creating Java String", e);
    }
    finally
    {
      FileUtil.closeQuietely(reader);
    }

    if (useJavaTextBlock)
    {
      result.append('\n');
      result.append(indent);
      result.append(BLOCK_DELIMITER);
      result.append(";\n");
    }

    return result.toString();
  }

}
