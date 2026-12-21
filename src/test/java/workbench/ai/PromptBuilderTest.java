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

import workbench.WbTestCase;

import workbench.db.DBID;

import workbench.gui.dbobjects.erd.ErdColumn;
import workbench.gui.dbobjects.erd.ErdModel;
import workbench.gui.dbobjects.erd.ErdTable;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class PromptBuilderTest
  extends WbTestCase
{
  public PromptBuilderTest()
  {
    super("PromptBuilderTest");
  }

  private static AiSchema createSchema()
  {
    ErdTable cliente = new ErdTable("k.cliente", "cliente", "cliente", false);
    cliente.addColumn(new ErdColumn("id", "integer", true));
    cliente.addColumn(new ErdColumn("ciudad", "varchar(40)", false));
    ErdModel model = new ErdModel();
    model.addTable(cliente);
    return new AiSchema("PUBLIC", model, null, null, 0);
  }

  private static EngineProfile informix()
  {
    return new EngineProfile(DBID.Informix.getId(), "Informix Dynamic Server", "12.10", "FIRST %max_rows%");
  }

  @Test
  public void testOrderSchemaThenEngineThenRequest()
  {
    AiPrompt prompt = PromptBuilder.build(informix(), createSchema(), "clientes de Cali", null);
    String user = prompt.getUser();

    int schemaPos = user.indexOf("DATABASE SCHEMA");
    int enginePos = user.indexOf("DATABASE ENGINE");
    int requestPos = user.indexOf("REQUEST");
    assertTrue(schemaPos >= 0);
    assertTrue(schemaPos < enginePos, "the schema must come before the engine");
    assertTrue(enginePos < requestPos, "the request must be last");

    assertTrue(user.contains("cliente(id integer PK, ciudad varchar(40))"));
    assertTrue(user.contains("Informix Dynamic Server, version 12.10"));
    assertTrue(user.contains("SELECT FIRST n"));
    assertTrue(user.endsWith("REQUEST\nclientes de Cali\n"), user);
    assertFalse(user.contains("ALREADY IN THE EDITOR"));
  }

  @Test
  public void testSystemPromptHasTheRules()
  {
    AiPrompt prompt = PromptBuilder.build(informix(), createSchema(), "x", null);
    String system = prompt.getSystem();
    assertTrue(system.contains("only the tables and columns that are listed in the schema"));
    assertTrue(system.contains("```sql"));
    assertTrue(system.contains("-- WARNING: this statement changes data or structure"));
    assertTrue(system.contains("dialect"));
  }

  @Test
  public void testCurrentSqlIsIncluded()
  {
    AiPrompt prompt = PromptBuilder.build(informix(), createSchema(), "add the city", "  select id from cliente;  ");
    String user = prompt.getUser();
    assertTrue(user.contains("SQL THAT IS ALREADY IN THE EDITOR"));
    assertTrue(user.contains("```sql\nselect id from cliente;\n```"), user);
    assertTrue(user.indexOf("ALREADY IN THE EDITOR") < user.indexOf("REQUEST"));
  }

  @Test
  public void testBlankSqlIsIgnored()
  {
    AiPrompt prompt = PromptBuilder.build(informix(), createSchema(), "x", "   \n ");
    assertFalse(prompt.getUser().contains("ALREADY IN THE EDITOR"));
  }

  @Test
  public void testVeryLongSqlIsCut()
  {
    String sql = "select 1;\n".repeat(5000);
    AiPrompt prompt = PromptBuilder.build(informix(), createSchema(), "x", sql);
    assertTrue(prompt.getUser().length() < PromptBuilder.MAX_CURRENT_SQL_LENGTH + 2000);
  }

  @Test
  public void testEmptySchema()
  {
    AiPrompt prompt = PromptBuilder.build(informix(), new AiSchema(null, null, null, null, 0), "x", null);
    assertTrue(prompt.getUser().contains("(no tables were found)"));
  }

  @Test
  public void testPreviewContainsEverythingThatIsSent()
  {
    AiPrompt prompt = PromptBuilder.build(informix(), createSchema(), "mi pedido", null);
    String preview = prompt.toPreviewText();
    assertTrue(preview.contains(prompt.getSystem()));
    assertTrue(preview.contains(prompt.getUser()));
    assertEquals(prompt.getSystem().length() + prompt.getUser().length(), prompt.length());
  }
}
