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

import java.util.List;
import java.util.Set;

import workbench.WbTestCase;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class TableSelectorTest
  extends WbTestCase
{
  private static final List<String> NAMES = List.of("cliente", "producto", "pedido", "linea_pedido", "factura", "empleado");

  public TableSelectorTest()
  {
    super("TableSelectorTest");
  }

  @Test
  public void testKeywords()
  {
    Set<String> words = TableSelector.keywords("Dame los clientes de Cali que compraron m\u00e1s de 3 veces este a\u00f1o");
    assertTrue(words.contains("clientes"));
    assertTrue(words.contains("cali"));
    assertTrue(words.contains("compraron"));
    assertTrue(words.contains("ano"), "accents must be removed");
    assertFalse(words.contains("los"));
    assertFalse(words.contains("dame"));
    assertFalse(words.contains("que"));
    assertFalse(words.contains("de"), "short words are ignored");
    assertFalse(words.contains("3"));
  }

  @Test
  public void testKeywordsOfEmptyRequest()
  {
    assertTrue(TableSelector.keywords(null).isEmpty());
    assertTrue(TableSelector.keywords("  ").isEmpty());
    assertTrue(TableSelector.keywords("show me all of the").isEmpty());
  }

  @Test
  public void testNameTokens()
  {
    assertEquals(List.of("linea", "pedido"), TableSelector.nameTokens("LINEA_PEDIDO"));
    assertEquals(List.of("linea", "pedido"), TableSelector.nameTokens("lineaPedido"));
    assertEquals(List.of("tab", "2024"), TableSelector.nameTokens("tab-2024"));
  }

  @Test
  public void testMatches()
  {
    assertTrue(TableSelector.matches("cliente", "clientes"));
    assertTrue(TableSelector.matches("pedidos", "pedido"));
    assertTrue(TableSelector.matches("order", "order"));
    assertFalse(TableSelector.matches("id", "identificador"), "very short words only match when they are equal");
    assertFalse(TableSelector.matches("cliente", "producto"));
  }

  @Test
  public void testSelectFindsPluralAndNameParts()
  {
    List<String> found = TableSelector.select(NAMES, "pedidos de los clientes", 10);
    assertEquals(List.of("cliente", "pedido", "linea_pedido"), found);
  }

  @Test
  public void testExactNameWinsOverPartialMatch()
  {
    List<String> found = TableSelector.select(List.of("linea_pedido", "pedido"), "pedido", 10);
    assertEquals(List.of("pedido", "linea_pedido"), found);
  }

  @Test
  public void testSingularAndPlural()
  {
    assertEquals(List.of("category"), TableSelector.select(List.of("category", "other"), "all categories", 10));
    assertEquals(List.of("CATEGORIES"), TableSelector.select(List.of("CATEGORIES", "OTHER"), "show the category", 10));
  }

  @Test
  public void testMaximum()
  {
    assertEquals(2, TableSelector.select(NAMES, "cliente producto pedido", 2).size());
    assertTrue(TableSelector.select(NAMES, "cliente", 0).isEmpty());
  }

  @Test
  public void testNoMatch()
  {
    assertTrue(TableSelector.select(NAMES, "xyz abc", 10).isEmpty());
    assertTrue(TableSelector.select(NAMES, null, 10).isEmpty());
    assertTrue(TableSelector.select(NAMES, "   ", 10).isEmpty());
  }
}
