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

import workbench.WbTestCase;

import workbench.gui.dbobjects.erd.ErdColumn;
import workbench.gui.dbobjects.erd.ErdModel;
import workbench.gui.dbobjects.erd.ErdRelation;
import workbench.gui.dbobjects.erd.ErdTable;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class SchemaDescriberTest
  extends WbTestCase
{
  public SchemaDescriberTest()
  {
    super("SchemaDescriberTest");
  }

  private static ErdTable table(String name, ErdColumn... columns)
  {
    ErdTable result = new ErdTable("key." + name, name, name, false);
    for (ErdColumn col : columns)
    {
      result.addColumn(col);
    }
    return result;
  }

  private static AiSchema createSchema()
  {
    ErdTable cliente = table("cliente", new ErdColumn("id", "integer", true), new ErdColumn("nombre", "varchar(60)", false));
    ErdTable pedido = table("pedido",
      new ErdColumn("id", "integer", true), new ErdColumn("cliente_id", "integer", false), new ErdColumn("fecha", "date", false));

    ErdModel model = new ErdModel();
    model.addTable(cliente);
    model.addTable(pedido);
    ErdRelation rel = new ErdRelation("fk_pedido_cliente", pedido, cliente);
    rel.addColumns("cliente_id", "id");
    model.addRelation(rel);
    return new AiSchema("PUBLIC", model, null, null, 0);
  }

  @Test
  public void testTablesAndForeignKeys()
  {
    String text = SchemaDescriber.describe(createSchema());
    assertTrue(text.startsWith("Schema: PUBLIC\n"));
    assertTrue(text.contains("TABLES:\n"));
    assertTrue(text.contains("cliente(id integer PK, nombre varchar(60))\n"), text);
    assertTrue(text.contains("pedido(id integer PK, cliente_id integer FK, fecha date)\n"), text);
    assertTrue(text.contains("FOREIGN KEYS:\npedido.cliente_id -> cliente.id\n"), text);
    assertFalse(text.contains("VIEWS"));
    assertFalse(text.contains("OTHER TABLES"));
  }

  @Test
  public void testCompositeForeignKey()
  {
    ErdTable base = table("base", new ErdColumn("id1", "integer", true), new ErdColumn("id2", "integer", true));
    ErdTable child = table("child", new ErdColumn("b1", "integer", false), new ErdColumn("b2", "integer", false));
    ErdModel model = new ErdModel();
    model.addTable(base);
    model.addTable(child);
    ErdRelation rel = new ErdRelation(null, child, base);
    rel.addColumns("b1", "id1");
    rel.addColumns("b2", "id2");
    model.addRelation(rel);

    String text = SchemaDescriber.describe(new AiSchema(null, model, null, null, 0));
    assertFalse(text.startsWith("Schema:"));
    assertTrue(text.contains("child(b1, b2) -> base(id1, id2)\n"), text);
  }

  @Test
  public void testViewsAndOtherObjects()
  {
    ErdTable view = table("v_pedidos", new ErdColumn("id", "integer", false), new ErdColumn("total", "numeric(12,2)", false));
    AiSchema schema = new AiSchema("PUBLIC", createSchema().getModel(), List.of(view), List.of("auditoria", "log"), 5);

    String text = SchemaDescriber.describe(schema);
    assertTrue(text.contains("VIEWS:\nv_pedidos(id integer, total numeric(12,2))\n"), text);
    assertTrue(text.contains("OTHER TABLES AND VIEWS"), text);
    assertTrue(text.contains("auditoria, log, and 5 more\n"), text);
  }

  @Test
  public void testOnlyOmittedObjects()
  {
    AiSchema schema = new AiSchema(null, new ErdModel(), null, null, 3);
    String text = SchemaDescriber.describe(schema);
    assertTrue(text.contains("and 3 more"), text);
    assertFalse(text.contains("TABLES:"));
  }

  @Test
  public void testLevelOfDetailIsReducedForLargeSchemas()
  {
    ErdModel model = new ErdModel();
    for (int i=0; i < 30; i++)
    {
      model.addTable(table("tabla" + i,
        new ErdColumn("id", "integer", true),
        new ErdColumn("nombre", "varchar(60)", false),
        new ErdColumn("descripcion", "varchar(200)", false)));
    }
    AiSchema schema = new AiSchema("PUBLIC", model, null, null, 0);

    String full = SchemaDescriber.describe(schema, Integer.MAX_VALUE);
    assertTrue(full.contains("varchar(60)"));

    String noTypes = SchemaDescriber.describe(schema, full.length() - 1);
    assertTrue(noTypes.length() < full.length());
    assertFalse(noTypes.contains("varchar"), noTypes);
    assertTrue(noTypes.contains("nombre"));
    assertTrue(noTypes.contains("id PK"));

    String keysOnly = SchemaDescriber.describe(schema, noTypes.length() - 1);
    assertTrue(keysOnly.length() < noTypes.length());
    assertFalse(keysOnly.contains("nombre"), keysOnly);
    assertTrue(keysOnly.contains("(key columns only)"));
    assertTrue(keysOnly.contains("tabla29(id PK)"));

    String cut = SchemaDescriber.describe(schema, 200);
    assertTrue(cut.length() <= 200, "length: " + cut.length());
    assertTrue(cut.contains("left out"));
  }
}
