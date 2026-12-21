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
package workbench.ai;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class GeneratedSqlTest
{
  private GeneratedSql create(String sql)
  {
    return new GeneratedSql(sql, "answer", "Claude (Anthropic)", "claude-test");
  }

  @Test
  public void testEditorTextForQuery()
  {
    GeneratedSql result = create("SELECT * FROM cliente");
    String text = result.toEditorText("clientes de\nCali", "AI assistant", "WARNING");
    assertEquals("-- AI assistant (Claude (Anthropic), claude-test): clientes de Cali\nSELECT * FROM cliente;\n", text);
  }

  @Test
  public void testWarningOnlyForStatementsThatChange()
  {
    String warning = "Changes data";
    String text = create("DELETE FROM cliente").toEditorText("borrar", "AI", warning);
    assertEquals("-- AI (Claude (Anthropic), claude-test): borrar\n-- Changes data\nDELETE FROM cliente;\n", text);

    text = create("SELECT 1").toEditorText("uno", "AI", warning);
    assertFalse(text.contains(warning));
  }

  @Test
  public void testNoEmptyLinesInsideTheStatement()
  {
    assertEquals("SELECT a\nFROM t\nWHERE x = 1", GeneratedSql.withoutEmptyLines("SELECT a\n\nFROM t\n   \r\nWHERE x = 1"));
    String text = create("SELECT a\n\nFROM t").toEditorText("x", "AI", "W");
    assertEquals("-- AI (Claude (Anthropic), claude-test): x\nSELECT a\nFROM t;\n", text);
  }

  @Test
  public void testSemicolon()
  {
    assertEquals("SELECT 1;", GeneratedSql.withSemicolon("SELECT 1"));
    assertEquals("SELECT 1;", GeneratedSql.withSemicolon("SELECT 1;"));
    assertEquals("SELECT 1;", GeneratedSql.withSemicolon("  SELECT 1;  \n"));
    assertEquals("SELECT 1\n-- end", GeneratedSql.withSemicolon("SELECT 1\n-- end"));
    assertEquals("", GeneratedSql.withSemicolon(" "));
  }

  @Test
  public void testLongRequestIsShortened()
  {
    String request = "a".repeat(500);
    String line = GeneratedSql.oneLine(request, 50);
    assertEquals(50, line.length());
    assertTrue(line.endsWith("..."));
    assertEquals("", GeneratedSql.oneLine(null, 50));
  }

  @Test
  public void testCommentOnlyAnswer()
  {
    GeneratedSql result = create("-- No hay una tabla de facturas.\n-- Prueba con pedido.");
    assertFalse(result.hasStatement());
    assertEquals("No hay una tabla de facturas. Prueba con pedido.", result.getCommentText());
  }
}
