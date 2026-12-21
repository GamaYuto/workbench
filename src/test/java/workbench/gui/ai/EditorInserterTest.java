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

import workbench.WbTestCase;

import workbench.gui.sql.EditorPanel;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class EditorInserterTest
  extends WbTestCase
{
  public EditorInserterTest()
  {
    super("EditorInserterTest");
  }

  private EditorPanel createEditor(String text, int caret)
  {
    EditorPanel editor = EditorPanel.createSqlEditor();
    editor.setText(text);
    editor.setCaretPosition(caret);
    return editor;
  }

  private static final String ASK = "-- ask\nSELECT 1;\n";

  @Test
  public void testInsertIntoEmptyEditor()
  {
    EditorPanel editor = createEditor("", 0);
    EditorInserter.insert(editor, ASK, false, null);
    assertEquals("-- ask\nSELECT 1;", editor.getText());
    assertEquals(editor.getText().length(), editor.getCaretPosition());
  }

  @Test
  public void testInsertBelowTheStatementOfTheCursor()
  {
    EditorPanel editor = createEditor("select * from a;\nselect * from b;", 0);
    EditorInserter.insert(editor, ASK, false, null);
    assertEquals("select * from a;\n\n-- ask\nSELECT 1;\n\nselect * from b;", editor.getText());
  }

  @Test
  public void testInsertBelowTheLastStatement()
  {
    EditorPanel editor = createEditor("select * from a;", 3);
    EditorInserter.insert(editor, ASK, false, null);
    assertEquals("select * from a;\n\n-- ask\nSELECT 1;", editor.getText());
    assertEquals(editor.getText().length(), editor.getCaretPosition());
  }

  /**
   * The cursor is in the first line of a statement that has several lines. The new text must not
   * go between the lines of that statement.
   */
  @Test
  public void testStatementWithSeveralLinesStaysComplete()
  {
    EditorPanel editor = createEditor("select facfue, facdoc\nfrom informix.factura;", 3);
    EditorInserter.insert(editor, ASK, false, null);
    assertEquals("select facfue, facdoc\nfrom informix.factura;\n\n-- ask\nSELECT 1;", editor.getText());
  }

  @Test
  public void testEmptyLineInsideTheStatement()
  {
    String script = "select a\n\nfrom t;\nselect b from c;";
    EditorPanel editor = createEditor(script, script.indexOf("\n\n") + 1);
    EditorInserter.insert(editor, ASK, false, null);
    assertEquals("select a\n\nfrom t;\n\n-- ask\nSELECT 1;\n\nselect b from c;", editor.getText());
  }

  @Test
  public void testCommentAfterTheSemicolonStaysInItsLine()
  {
    EditorPanel editor = createEditor("select 1; -- one\nselect 2;", 2);
    EditorInserter.insert(editor, ASK, false, null);
    assertEquals("select 1; -- one\n\n-- ask\nSELECT 1;\n\nselect 2;", editor.getText());
  }

  @Test
  public void testInsertIntoEmptyLine()
  {
    EditorPanel editor = createEditor("select * from a;\n\nselect * from b;", "select * from a;\n".length());
    EditorInserter.insert(editor, ASK, false, null);
    assertEquals("select * from a;\n\n-- ask\nSELECT 1;\n\nselect * from b;", editor.getText());
  }

  @Test
  public void testReplaceSelection()
  {
    EditorPanel editor = createEditor("select * from a;\nselect * from b;", 0);
    editor.select(0, "select * from a;".length());
    EditorInserter.insert(editor, "-- ask\nSELECT 2;\n", true, null);
    assertEquals("-- ask\nSELECT 2;\nselect * from b;", editor.getText());
    assertEquals("-- ask\nSELECT 2;".length(), editor.getCaretPosition());
  }

  /**
   * Only the first line of a statement is selected. The whole statement is replaced,
   * not just that line (the rest would be left as a statement that does not work).
   */
  @Test
  public void testSelectionOfPartOfAStatementReplacesTheWholeStatement()
  {
    String script = "select facfue, facdoc\nfrom informix.factura;\nselect * from b;";
    EditorPanel editor = createEditor(script, 0);
    editor.select(0, "select facfue, facdoc".length());

    EditorInserter.selectWholeStatements(editor, null);
    assertEquals("select facfue, facdoc\nfrom informix.factura;", editor.getSelectedText());

    EditorInserter.insert(editor, "SELECT 2;", true, null);
    assertEquals("SELECT 2;\nselect * from b;", editor.getText());
  }

  @Test
  public void testSelectionOfSeveralStatements()
  {
    String script = "select 1;\nselect 2;\nselect 3;";
    EditorPanel editor = createEditor(script, 0);
    editor.select(script.indexOf("1"), script.indexOf("2") + 1);
    EditorInserter.selectWholeStatements(editor, null);
    assertEquals("select 1;\nselect 2;", editor.getSelectedText());
  }

  @Test
  public void testSelectionOutsideOfStatementsStays()
  {
    String script = "select 1;\n\n\n\nselect 2;";
    EditorPanel editor = createEditor(script, 0);
    editor.select(script.indexOf(";") + 2, script.indexOf(";") + 4);
    int start = editor.getSelectionStart();
    int end = editor.getSelectionEnd();
    EditorInserter.selectWholeStatements(editor, null);
    assertEquals(start, editor.getSelectionStart());
    assertEquals(end, editor.getSelectionEnd());
  }

  @Test
  public void testNoSelectionMeansInsert()
  {
    EditorPanel editor = createEditor("select * from a;", 0);
    EditorInserter.insert(editor, "SELECT 2;", true, null);
    assertEquals("select * from a;\n\nSELECT 2;", editor.getText());
  }
}
