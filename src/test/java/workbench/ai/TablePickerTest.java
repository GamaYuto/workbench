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

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class TablePickerTest
{
  private static final List<String> NAMES = List.of("FACTURA", "HCPACIEN", "SIIDED", "cliente", "pedido_linea");

  @Test
  public void testPromptHasAllNamesAndTheRequest()
  {
    AiPrompt prompt = TablePicker.buildPrompt(NAMES, "las facturas de un paciente", "select 1");
    String user = prompt.getUser();
    assertTrue(user.contains("TABLES AND VIEWS (5)"));
    assertTrue(user.contains("FACTURA, HCPACIEN, SIIDED, cliente, pedido_linea"));
    assertTrue(user.contains("las facturas de un paciente"));
    assertTrue(user.contains("select 1"));
    assertTrue(prompt.getSystem().contains("NONE"));
    assertFalse(user.contains("null"));
  }

  @Test
  public void testPromptWithoutEditorText()
  {
    String user = TablePicker.buildPrompt(NAMES, "x", null).getUser();
    assertFalse(user.contains("ALREADY IN THE EDITOR"));
  }

  @Test
  public void testVeryManyNamesAreCut()
  {
    List<String> names = new ArrayList<>();
    for (int i = 0; i < TablePicker.MAX_NAMES + 50; i++) names.add("T" + i);
    String user = TablePicker.buildPrompt(names, "x", null).getUser();
    assertTrue(user.contains("50 more names are not listed"));
    assertTrue(user.contains("T" + (TablePicker.MAX_NAMES - 1)));
    assertFalse(user.contains("T" + TablePicker.MAX_NAMES + ","));
  }

  @Test
  public void testPromptWithColumns()
  {
    java.util.Map<String, List<String>> columns = new java.util.HashMap<>();
    columns.put("factura", List.of("facfue", "facdoc", "pacid"));
    columns.put("HCPACIEN", List.of("id", "documento"));
    String user = TablePicker.buildPrompt(NAMES, columns, "x", null).getUser();
    assertTrue(user.contains("each followed by its first columns"));
    assertTrue(user.contains("FACTURA: facfue, facdoc, pacid"), "names are found independent of upper and lower case");
    assertTrue(user.contains("HCPACIEN: id, documento"));
    assertTrue(user.contains("\nSIIDED\n"), "a table without columns is listed with its name");
  }

  @Test
  public void testFewerColumnsWhenTheListIsTooLong()
  {
    List<String> names = new ArrayList<>();
    java.util.Map<String, List<String>> columns = new java.util.HashMap<>();
    for (int i = 0; i < 600; i++)
    {
      names.add("TABLA_NUMERO_" + i);
      List<String> cols = new ArrayList<>();
      for (int c = 0; c < 20; c++) cols.add("COLUMNA_NUMERO_" + c);
      columns.put("TABLA_NUMERO_" + i, cols);
    }
    String user = TablePicker.buildPrompt(names, columns, "x", null).getUser();
    assertTrue(user.length() < TablePicker.MAX_LIST_CHARS + 2000);
    assertTrue(user.contains("COLUMNA_NUMERO_4, ..."), "only the first 5 columns");
    assertFalse(user.contains("COLUMNA_NUMERO_5,"));
  }

  @Test
  public void testOnlyNamesWhenEvenFewColumnsAreTooMuch()
  {
    List<String> names = new ArrayList<>();
    java.util.Map<String, List<String>> columns = new java.util.HashMap<>();
    for (int i = 0; i < 5000; i++)
    {
      names.add("TABLA_CON_NOMBRE_MUY_LARGO_NUMERO_" + i);
      columns.put("TABLA_CON_NOMBRE_MUY_LARGO_NUMERO_" + i, List.of("COLUMNA_UNO_LARGA", "COLUMNA_DOS_LARGA", "COLUMNA_TRES_LARGA", "COLUMNA_CUATRO_LARGA", "COLUMNA_CINCO_LARGA"));
    }
    String user = TablePicker.buildPrompt(names, columns, "x", null).getUser();
    assertFalse(user.contains("COLUMNA_UNO_LARGA"));
    assertFalse(user.contains("first columns"));
    assertTrue(user.contains("TABLA_CON_NOMBRE_MUY_LARGO_NUMERO_4999"));
  }

  @Test
  public void testParseOnePerLine()
  {
    assertEquals(List.of("HCPACIEN", "FACTURA"), TablePicker.parse("HCPACIEN\nFACTURA\n", NAMES));
  }

  @Test
  public void testParseDecoratedAnswer()
  {
    String answer = "- `hcpacien`\n2. \"Factura\"\n* informix.SIIDED\n3) [cliente]";
    assertEquals(List.of("HCPACIEN", "FACTURA", "SIIDED", "cliente"), TablePicker.parse(answer, NAMES));
  }

  @Test
  public void testParseCommaSeparatedAndDuplicates()
  {
    assertEquals(List.of("FACTURA", "HCPACIEN"), TablePicker.parse("factura, hcpacien, FACTURA", NAMES));
  }

  @Test
  public void testUnknownNamesAndNoneAreIgnored()
  {
    assertTrue(TablePicker.parse("NONE", NAMES).isEmpty());
    assertTrue(TablePicker.parse("", NAMES).isEmpty());
    assertTrue(TablePicker.parse(null, NAMES).isEmpty());
    assertEquals(List.of("FACTURA"), TablePicker.parse("tabla_inventada\nFACTURA\nother.not_here", NAMES));
  }

  @Test
  public void testAtMostTheMaximum()
  {
    List<String> names = new ArrayList<>();
    StringBuilder answer = new StringBuilder();
    for (int i = 0; i < 60; i++)
    {
      names.add("T" + i);
      answer.append("T").append(i).append('\n');
    }
    assertEquals(TablePicker.MAX_PICKED, TablePicker.parse(answer.toString(), names).size());
  }
}
