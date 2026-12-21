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

import workbench.TestUtil;
import workbench.WbTestCase;

import workbench.db.ConnectionMgr;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class SqlAssistantTest
  extends WbTestCase
{
  public SqlAssistantTest()
  {
    super("SqlAssistantTest");
  }

  @AfterEach
  public void tearDown()
    throws Exception
  {
    ConnectionMgr.getInstance().disconnectAll();
  }

  private WbConnection createDb()
    throws Exception
  {
    WbConnection con = getTestUtil().getConnection();
    String script =
      """
      create table cliente (id integer primary key, nombre varchar(60) not null, ciudad varchar(40));
      create table pedido (id integer primary key, cliente_id integer not null, fecha date,
        constraint fk_ped_cli foreign key (cliente_id) references cliente(id));
      create view v_pedidos as select p.id, c.nombre from pedido p join cliente c on c.id = p.cliente_id;
      commit;
      """;
    TestUtil.executeScript(con, script);
    return con;
  }

  private static class FakeProvider
    implements AiProvider
  {
    private final String answer;
    private final java.util.function.Function<AiPrompt, String> answers;
    AiPrompt received;
    final List<AiPrompt> all = new java.util.ArrayList<>();

    FakeProvider(String answer)
    {
      this.answer = answer;
      this.answers = null;
    }

    FakeProvider(java.util.function.Function<AiPrompt, String> answers)
    {
      this.answer = null;
      this.answers = answers;
    }

    @Override
    public AiService getService()
    {
      return AiService.ANTHROPIC;
    }

    @Override
    public String getModel()
    {
      return "fake-model";
    }

    @Override
    public String complete(AiPrompt prompt)
    {
      received = prompt;
      all.add(prompt);
      return answers == null ? answer : answers.apply(prompt);
    }

    @Override
    public List<String> listModels()
    {
      return List.of();
    }
  }

  @Test
  public void testCurrentSchemaIsFirstTarget()
    throws Exception
  {
    SqlAssistant assistant = new SqlAssistant(createDb());
    SchemaTarget current = assistant.getCurrentTarget();
    assertEquals("PUBLIC", current.getSchema());

    List<SchemaTarget> targets = assistant.listTargets();
    assertEquals(current, targets.get(0));
    assertTrue(targets.size() >= 2, "H2 has more than one schema (INFORMATION_SCHEMA)");
    assertEquals(1, targets.stream().filter(t -> "PUBLIC".equals(t.getSchema())).count());
  }

  @Test
  public void testTableNames()
    throws Exception
  {
    SqlAssistant assistant = new SqlAssistant(createDb());
    List<String> names = assistant.listTableNames(assistant.getCurrentTarget());
    assertEquals(List.of("CLIENTE", "PEDIDO", "V_PEDIDOS"), names);
  }

  @Test
  public void testPromptContainsEverything()
    throws Exception
  {
    SqlAssistant assistant = new SqlAssistant(createDb());
    AiPrompt prompt = assistant.buildPrompt(assistant.getCurrentTarget(), "clientes de Cali", "select 1", null);
    assertNotNull(prompt);
    String text = prompt.getUser();
    assertTrue(text.contains("CLIENTE"));
    assertTrue(text.contains("PEDIDO"));
    assertTrue(text.contains("H2"));
    assertTrue(text.contains("clientes de Cali"));
    assertTrue(text.contains("select 1"));
    // schema first, then the engine, then the request
    assertTrue(text.indexOf("DATABASE SCHEMA") < text.indexOf("DATABASE ENGINE"));
    assertTrue(text.indexOf("DATABASE ENGINE") < text.indexOf("REQUEST"));
  }

  @Test
  public void testSecondRequestUsesTheSameSchemaReading()
    throws Exception
  {
    WbConnection con = createDb();
    SqlAssistant assistant = new SqlAssistant(con);
    SchemaTarget target = assistant.getCurrentTarget();
    AiPrompt first = assistant.buildPrompt(target, "uno", null, null);

    // a table that is created later is not seen until the schema is read again
    TestUtil.executeScript(con, "create table nuevo (id integer primary key); commit;");
    AiPrompt second = assistant.buildPrompt(target, "dos", null, null);
    assertFalse(second.getUser().contains("NUEVO"));
    assertEquals(first.getUser().indexOf("DATABASE SCHEMA"), second.getUser().indexOf("DATABASE SCHEMA"));

    assistant.refresh();
    AiPrompt third = assistant.buildPrompt(target, "tres", null, null);
    assertTrue(third.getUser().contains("NUEVO"));
  }

  @Test
  public void testRequestWorksAfterCancel()
    throws Exception
  {
    SqlAssistant assistant = new SqlAssistant(createDb());
    SchemaTarget target = assistant.getCurrentTarget();
    assistant.cancel(); // nothing is running, nothing happens
    assertNotNull(assistant.buildPrompt(target, "uno", null, null));

    SchemaContext context = new SchemaContext(createDb(), null, "PUBLIC");
    context.cancel();
    assertNotNull(context.load("uno", Set.of()), "a cancel must not break the next request");
  }

  @Test
  public void testGenerate()
    throws Exception
  {
    SqlAssistant assistant = new SqlAssistant(createDb());
    FakeProvider provider = new FakeProvider("Here you go:\n```sql\nSELECT nombre FROM cliente WHERE ciudad = 'Cali'\n```\nAnything else?");
    AiPrompt prompt = new AiPrompt("system", "user");

    GeneratedSql result = assistant.generate(provider, prompt);
    assertSame(prompt, provider.received);
    assertEquals("SELECT nombre FROM cliente WHERE ciudad = 'Cali'", result.getSql());
    assertEquals("Claude (Anthropic)", result.getServiceName());
    assertEquals("fake-model", result.getModel());
    assertTrue(result.hasStatement());
    assertFalse(result.changesData());
    assertTrue(result.getAnswer().startsWith("Here you go"));
  }

  @Test
  public void testGenerateDetectsChangingStatement()
    throws Exception
  {
    SqlAssistant assistant = new SqlAssistant(createDb());
    GeneratedSql result = assistant.generate(new FakeProvider("```sql\nDELETE FROM pedido\n```"), new AiPrompt("s", "u"));
    assertTrue(result.changesData());
  }

  @Test
  public void testLargeSchemaTablesAreChosenByTheAi()
    throws Exception
  {
    WbConnection con = getTestUtil().getConnection();
    StringBuilder script = new StringBuilder();
    for (int i = 0; i < 130; i++)
    {
      script.append("create table t").append(i).append(" (id integer primary key, valor varchar(10));\n");
    }
    script.append("create table hcpacien (id integer primary key, documento varchar(20), nombres varchar(80));\n");
    script.append("create table factura (facfue char(2), facdoc integer, pacid integer);\n");
    script.append("commit;\n");
    TestUtil.executeScript(con, script.toString());

    SqlAssistant assistant = new SqlAssistant(con);
    SchemaTarget target = assistant.getCurrentTarget();
    String request = "las facturas de un paciente";

    // comparing words finds "factura", but not "hcpacien"
    AiPrompt local = assistant.buildPrompt(target, request, null, null);
    assertTrue(local.getUser().contains("FACDOC"));
    assertFalse(local.getUser().contains("DOCUMENTO"));

    // the AI knows that "hcpacien" are the patients
    FakeProvider provider = new FakeProvider(p -> p.getSystem().contains("find the tables") ? "HCPACIEN\nFACTURA" : "```sql\nSELECT 1\n```");
    List<String> names = assistant.listTableNames(target);
    assertEquals(132, names.size());
    assertTrue(assistant.needsTablePicking(names));
    List<String> picked = assistant.pickTables(provider, target, names, request, null);
    assertEquals(List.of("HCPACIEN", "FACTURA"), picked);
    String firstStep = provider.received.getUser();
    assertTrue(firstStep.contains("T129"), "the names of all tables are sent");
    assertTrue(firstStep.contains("HCPACIEN: ID, DOCUMENTO, NOMBRES"), "with the first columns of the tables");
    assertTrue(firstStep.contains("FACTURA: FACFUE, FACDOC, PACID"));

    AiPrompt complete = assistant.buildPrompt(target, request, null, picked);
    assertTrue(complete.getUser().contains("DOCUMENTO"));
    assertTrue(complete.getUser().contains("FACDOC"));
  }

  @Test
  public void testColumnNamesOfTheWholeSchema()
    throws Exception
  {
    WbConnection con = createDb();
    SchemaContext context = new SchemaContext(con, null, "PUBLIC");
    java.util.Map<String, List<String>> columns = context.loadColumnNames();
    assertEquals(List.of("ID", "NOMBRE", "CIUDAD"), columns.get("CLIENTE"));
    assertEquals(List.of("ID", "CLIENTE_ID", "FECHA"), columns.get("PEDIDO"));
    assertEquals(List.of("ID", "NOMBRE"), columns.get("V_PEDIDOS"));
    assertSame(columns, context.loadColumnNames(), "they are read only once");
    context.refresh();
    assertNotSame(columns, context.loadColumnNames());
  }

  @Test
  public void testCatalogQueryPerDbms()
  {
    String informix = SchemaReader.columnCatalogSql("informix_dynamic_server");
    assertNotNull(informix);
    assertTrue(informix.contains("systables"));
    assertTrue(informix.contains("syscolumns"));
    assertTrue(informix.contains("t.owner = ?"));
    assertTrue(SchemaReader.columnCatalogSql("oracle").contains("all_tab_columns"));
    assertTrue(SchemaReader.columnCatalogSql("postgresql").contains("information_schema.columns"));
    assertTrue(SchemaReader.columnCatalogSql("h2").contains("information_schema.columns"));
    // an unknown DBMS: nothing is read, the JDBC call getColumns() for a whole schema can take minutes
    assertNull(SchemaReader.columnCatalogSql("firebird"));
    assertNull(SchemaReader.columnCatalogSql("_$unknown$_"));
  }

  @Test
  public void testSmallSchemaNeedsNoPicking()
    throws Exception
  {
    SqlAssistant assistant = new SqlAssistant(createDb());
    assertFalse(assistant.needsTablePicking(assistant.listTableNames(assistant.getCurrentTarget())));
  }
}
