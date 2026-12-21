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

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import workbench.TestUtil;
import workbench.WbTestCase;

import workbench.db.ConnectionMgr;
import workbench.db.WbConnection;

import workbench.gui.dbobjects.erd.ErdTable;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class SchemaContextTest
  extends WbTestCase
{
  public SchemaContextTest()
  {
    super("SchemaContextTest");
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
      create table producto (id integer primary key, nombre varchar(60), precio numeric(12,2));
      create table pedido (id integer primary key, cliente_id integer not null, fecha date,
        constraint fk_ped_cli foreign key (cliente_id) references cliente(id));
      create table linea_pedido (pedido_id integer not null, producto_id integer not null, cantidad integer,
        primary key (pedido_id, producto_id),
        constraint fk_lin_ped foreign key (pedido_id) references pedido(id),
        constraint fk_lin_prod foreign key (producto_id) references producto(id));
      create view v_pedidos as select p.id, c.nombre from pedido p join cliente c on c.id = p.cliente_id;
      commit;
      """;
    TestUtil.executeScript(con, script);
    return con;
  }

  private static Set<String> names(AiSchema schema)
  {
    Set<String> result = new HashSet<>();
    for (ErdTable table : schema.getTables())
    {
      result.add(table.getName());
    }
    return result;
  }

  @Test
  public void testSmallSchemaIsReadCompletely()
    throws Exception
  {
    WbConnection con = createDb();
    SchemaContext context = new SchemaContext(con, null, "PUBLIC");
    AiSchema schema = context.load("anything", null);

    assertNotNull(schema);
    assertEquals(Set.of("CLIENTE", "PRODUCTO", "PEDIDO", "LINEA_PEDIDO"), names(schema));
    assertEquals(3, schema.getRelations().size());
    assertEquals(1, schema.getViews().size());
    assertEquals("V_PEDIDOS", schema.getViews().get(0).getName());
    assertEquals(2, schema.getViews().get(0).getColumns().size());
    assertTrue(schema.getOtherObjects().isEmpty());
    assertEquals(0, schema.getOmittedObjects());
    assertEquals("PUBLIC", schema.getSchemaName());

    String text = SchemaDescriber.describe(schema);
    assertTrue(text.contains("CLIENTE(ID INTEGER PK, NOMBRE CHARACTER VARYING(60), CIUDAD CHARACTER VARYING(40))")
            || text.contains("CLIENTE(ID INTEGER PK, NOMBRE VARCHAR(60), CIUDAD VARCHAR(40))"), text);
    assertTrue(text.contains("PEDIDO.CLIENTE_ID -> CLIENTE.ID"), text);
    assertTrue(text.contains("LINEA_PEDIDO.PEDIDO_ID -> PEDIDO.ID"), text);
    assertTrue(text.contains("V_PEDIDOS("), text);
  }

  @Test
  public void testResultIsKeptUntilRefresh()
    throws Exception
  {
    WbConnection con = createDb();
    SchemaContext context = new SchemaContext(con, null, "PUBLIC");
    AiSchema first = context.load("a", null);
    AiSchema second = context.load("b", null);
    assertSame(first, second, "the structure is only read once");

    TestUtil.executeScript(con, "create table nueva (id integer primary key); commit;");
    assertSame(first, context.load("c", null));
    assertFalse(names(first).contains("NUEVA"));

    context.refresh();
    AiSchema third = context.load("d", null);
    assertNotSame(first, third);
    assertTrue(names(third).contains("NUEVA"));
  }

  @Test
  public void testLargeSchemaOnlyReadsTheRelevantTables()
    throws Exception
  {
    WbConnection con = createDb();
    // 5 objects, but only 3 are read completely
    SchemaContext context = new SchemaContext(new SchemaReader(con), null, "PUBLIC", 3, 1);

    AiSchema schema = context.load("pedido", null);
    assertNotNull(schema);
    // PEDIDO matches the request, CLIENTE is added because PEDIDO references it
    assertEquals(Set.of("PEDIDO", "CLIENTE"), names(schema));
    assertTrue(schema.getViews().isEmpty());
    assertEquals(Set.of("LINEA_PEDIDO", "PRODUCTO", "V_PEDIDOS"), new HashSet<>(schema.getOtherObjects()));

    String text = SchemaDescriber.describe(schema);
    assertTrue(text.contains("OTHER TABLES AND VIEWS"), text);
    assertTrue(text.contains("PRODUCTO"), text);
    assertFalse(text.contains("PRECIO"), "the columns of tables that are not relevant must not be sent");
  }

  @Test
  public void testLargeSchemaWithTablesChosenByTheUser()
    throws Exception
  {
    WbConnection con = createDb();
    SchemaContext context = new SchemaContext(new SchemaReader(con), null, "PUBLIC", 3, 1);

    AiSchema schema = context.load("nothing that matches", List.of("producto"));
    assertEquals(Set.of("PRODUCTO"), names(schema));
    assertEquals(Set.of("CLIENTE", "PEDIDO", "LINEA_PEDIDO", "V_PEDIDOS"), new HashSet<>(schema.getOtherObjects()));
  }

  @Test
  public void testLargeSchemaWithoutAnyMatchListsTheNames()
    throws Exception
  {
    WbConnection con = createDb();
    SchemaContext context = new SchemaContext(new SchemaReader(con), null, "PUBLIC", 3, 1);

    AiSchema schema = context.load("zzz qqq", null);
    assertTrue(schema.getTables().isEmpty());
    assertEquals(5, schema.getOtherObjects().size());
    assertFalse(schema.isEmpty());
  }

  @Test
  public void testForCurrentSchema()
    throws Exception
  {
    WbConnection con = createDb();
    SchemaContext context = SchemaContext.forCurrentSchema(con);
    assertEquals("PUBLIC", context.getSchemaName());
    AiSchema schema = context.load("x", null);
    assertTrue(names(schema).contains("CLIENTE"));
  }

  @Test
  public void testEmptySchema()
    throws Exception
  {
    WbConnection con = getTestUtil().getConnection();
    SchemaContext context = new SchemaContext(con, null, "PUBLIC");
    AiSchema schema = context.load("x", null);
    assertNotNull(schema);
    assertTrue(schema.isEmpty());
  }
}
