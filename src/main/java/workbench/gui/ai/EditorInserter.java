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
package workbench.gui.ai;

import java.util.ArrayList;
import java.util.List;

import workbench.db.WbConnection;

import workbench.gui.editor.JEditTextArea;

import workbench.sql.DelimiterDefinition;
import workbench.sql.parser.ScriptParser;

import workbench.util.StringUtil;

/**
 * Puts the SQL of the assistant into the editor, so that the user can read it and run it.
 * <br/>
 * The statement is never run by the assistant.
 * <br/>
 * The text is never put into the middle of another statement: the places are always
 * between two statements, so that the statements that are already in the editor stay complete.
 */
public class EditorInserter
{
  private EditorInserter()
  {
  }

  /**
   * A change of the text of the editor: the text from offset to offset + removeLength is replaced by the new text.
   */
  static class Edit
  {
    final int offset;
    final int removeLength;
    final String text;
    final int caretAfter;

    Edit(int offset, int removeLength, String text, int caretAfter)
    {
      this.offset = offset;
      this.removeLength = removeLength;
      this.text = text;
      this.caretAfter = caretAfter;
    }
  }

  /**
   * Makes the selection of the editor cover complete statements.
   * <br/>
   * If only a part of a statement is selected (e.g. the first line), the assistant would send only that part to the AI
   * and replacing the selection would leave the rest of the old statement behind. That rest would be
   * a statement that can not be run. So the selection grows to the start of the first and the end of the last statement
   * it touches.
   * <br/>
   * If the selection is not in a statement, it stays as it is.
   */
  public static void selectWholeStatements(JEditTextArea editor, WbConnection connection)
  {
    if (!editor.isTextSelected()) return;
    int start = editor.getSelectionStart();
    int end = editor.getSelectionEnd();
    int[] range = expandToStatements(editor.getText(), start, end, connection);
    if (range[0] != start || range[1] != end)
    {
      editor.select(range[0], range[1]);
    }
  }

  /**
   * Puts the text into the editor.
   * <ul>
   * <li>If the selected text should be replaced (and there is a selection), the statements of the selection
   *     are replaced.</li>
   * <li>If the cursor is in a statement, the text is inserted below that statement.</li>
   * <li>If the cursor is in an empty line between statements, the text is inserted there.</li>
   * </ul>
   * The text is always separated by an empty line from the statements before and after it.
   * The cursor is placed at the end of the inserted statement.
   *
   * @param editor            the editor
   * @param text              the text to insert (a trailing line break is allowed)
   * @param replaceSelection  if true and there is a selection, it is replaced by the text
   * @param connection        the connection of the editor, used to find the end of the statements (may be null)
   */
  public static void insert(JEditTextArea editor, String text, boolean replaceSelection, WbConnection connection)
  {
    boolean replace = replaceSelection && editor.isTextSelected();
    Edit edit = plan(editor.getText(), editor.getSelectionStart(), editor.getSelectionEnd(), editor.getCaretPosition(), replace, text, connection);

    if (edit.removeLength > 0)
    {
      editor.select(edit.offset, edit.offset + edit.removeLength);
      editor.setSelectedText(edit.text);
    }
    else
    {
      editor.insertText(edit.offset, edit.text);
    }
    editor.setCaretPosition(edit.caretAfter);
  }

  /**
   * Finds out what has to be changed in the script. Works only on the text, so that it can be tested without an editor.
   */
  static Edit plan(String script, int selectionStart, int selectionEnd, int caret, boolean replaceSelection, String text, WbConnection connection)
  {
    String block = StringUtil.rtrim(text.replace("\r\n", "\n"));
    List<int[]> statements = findStatements(script, connection);

    if (replaceSelection && selectionEnd > selectionStart)
    {
      int[] range = expandToStatements(statements, selectionStart, selectionEnd);
      return new Edit(range[0], range[1] - range[0], block, range[0] + block.length());
    }

    int[] current = null;
    for (int[] range : statements)
    {
      if (caret >= range[0] && caret <= range[1])
      {
        current = range;
        break;
      }
    }

    int lineStart = lineStart(script, caret);
    int lineEnd = lineEnd(script, caret);
    boolean lineIsBlank = StringUtil.isBlank(script.substring(lineStart, lineEnd));

    if (current == null && lineIsBlank)
    {
      // an empty line between statements (or an empty editor): the text goes into this line
      String before = "";
      if (lineStart > 0 && !isBlankLine(script, lineStart - 1)) before = "\n";
      String after = "";
      int nextLine = script.startsWith("\r\n", lineEnd) ? lineEnd + 2 : lineEnd + 1;
      if (nextLine < script.length() && !isBlankLine(script, nextLine)) after = "\n";
      String toInsert = before + block + after;
      return new Edit(lineStart, 0, toInsert, lineStart + before.length() + block.length());
    }

    int position = lineEnd;
    if (current != null)
    {
      // below the statement: the rest of its last line stays where it is (e.g. a comment after the semicolon)
      position = current[1];
      int end = lineEnd(script, position);
      String rest = script.substring(position, end).trim();
      if (rest.isEmpty() || rest.startsWith("--"))
      {
        position = end;
      }
    }

    String after = "";
    if (position < script.length() && !startsWithEmptyLine(script, position))
    {
      after = "\n";
    }
    String toInsert = "\n\n" + block + after;
    return new Edit(position, 0, toInsert, position + 2 + block.length());
  }

  /**
   * Finds the start of the first and the end of the last statement that is touched by the selection.
   */
  static int[] expandToStatements(String script, int selectionStart, int selectionEnd, WbConnection connection)
  {
    return expandToStatements(findStatements(script, connection), selectionStart, selectionEnd);
  }

  private static int[] expandToStatements(List<int[]> statements, int selectionStart, int selectionEnd)
  {
    int start = Integer.MAX_VALUE;
    int end = -1;
    for (int[] range : statements)
    {
      if (range[0] < selectionEnd && range[1] > selectionStart)
      {
        start = Math.min(start, range[0]);
        end = Math.max(end, range[1]);
      }
    }
    if (end < 0) return new int[] { selectionStart, selectionEnd };
    return new int[] { start, end };
  }

  /**
   * Finds the statements of the script, as the editor runs them.
   *
   * @return for each statement the position of its first character and the position behind its delimiter
   */
  static List<int[]> findStatements(String script, WbConnection connection)
  {
    List<int[]> result = new ArrayList<>();
    if (StringUtil.isBlank(script)) return result;

    ScriptParser parser = ScriptParser.createScriptParser(connection);
    parser.setScript(script);
    int count = parser.getSize();
    for (int i = 0; i < count; i++)
    {
      int start = parser.getStartPosForCommand(i);
      int end = parser.getEndPosForCommand(i);
      if (start < 0 || end < start) continue;
      DelimiterDefinition delimiter = parser.getDelimiterUsed(i);
      result.add(new int[] { start, skipDelimiter(script, end, delimiter) });
    }
    return result;
  }

  /**
   * The end of a statement as the parser reports it is in front of the delimiter.
   */
  private static int skipDelimiter(String script, int end, DelimiterDefinition delimiter)
  {
    String delim = delimiter == null ? ";" : delimiter.getDelimiter();
    if (StringUtil.isEmpty(delim)) return end;

    int pos = end;
    while (pos < script.length() && Character.isWhitespace(script.charAt(pos)))
    {
      pos++;
    }
    if (script.regionMatches(true, pos, delim, 0, delim.length()))
    {
      return pos + delim.length();
    }
    return end;
  }

  /**
   * The start of the line (the position behind the previous line break, or 0).
   */
  private static int lineStart(String script, int pos)
  {
    int p = Math.min(pos, script.length());
    while (p > 0 && script.charAt(p - 1) != '\n')
    {
      p--;
    }
    return p;
  }

  /**
   * The end of the line (the position of the line break, or the length of the script).
   */
  private static int lineEnd(String script, int pos)
  {
    int p = Math.min(pos, script.length());
    while (p < script.length() && script.charAt(p) != '\n' && script.charAt(p) != '\r')
    {
      p++;
    }
    return p;
  }

  /**
   * Checks if the line that contains the given position has no text.
   */
  private static boolean isBlankLine(String script, int pos)
  {
    int p = Math.min(pos, script.length());
    int start = lineStart(script, p);
    int end = lineEnd(script, p);
    return StringUtil.isBlank(script.substring(start, end));
  }

  /**
   * Checks if the text from the position on (a line break) is followed by an empty line.
   */
  private static boolean startsWithEmptyLine(String script, int pos)
  {
    int breaks = 0;
    for (int i = pos; i < script.length(); i++)
    {
      char c = script.charAt(i);
      if (c == '\n')
      {
        breaks++;
        if (breaks >= 2) return true;
      }
      else if (!Character.isWhitespace(c))
      {
        return false;
      }
    }
    // only blanks until the end of the text
    return true;
  }
}
