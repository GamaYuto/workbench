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
package workbench.gui.dbobjects.erd;

import java.util.ArrayList;
import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;

import workbench.db.ConnectionMgr;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ErdModelBuilderTest
  extends WbTestCase
{
  public ErdModelBuilderTest()
  {
    super("ErdModelBuilderTest");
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
      create table base (id1 integer not null, id2 integer not null, name varchar(50), primary key (id1, id2));
      create table child (
        id integer not null primary key,
        base_id1 integer not null,
        base_id2 integer not null,
        constraint fk_child_base foreign key (base_id1, base_id2) references base (id1, id2)
      );
      create table grandchild (
        id integer not null primary key,
        child_id integer not null,
        other_id integer,
        constraint fk_grand_child foreign key (child_id) references child (id)
      );
      create table employee (
        id integer not null primary key,
        boss_id integer,
        constraint fk_boss foreign key (boss_id) references employee (id)
      );
      create table lonely (id integer not null primary key);
      commit;
      """;
    TestUtil.executeScript(con, script);
    return con;
  }

  private List<TableIdentifier> asList(WbConnection con, String... names)
  {
    List<TableIdentifier> result = new ArrayList<>();
    for (String name : names)
    {
      TableIdentifier tbl = new TableIdentifier(name);
      tbl.adjustCase(con);
      result.add(tbl);
    }
    return result;
  }

  private ErdTable find(ErdModel model, String name)
  {
    for (ErdTable tbl : model.getTables())
    {
      if (tbl.getName().equalsIgnoreCase(name)) return tbl;
    }
    return null;
  }

  private ErdRelation findRelation(ErdModel model, String name)
  {
    for (ErdRelation rel : model.getRelations())
    {
      if (name.equalsIgnoreCase(rel.getName())) return rel;
    }
    return null;
  }

  @Test
  public void testRetrieveTables()
    throws Exception
  {
    WbConnection con = createDb();
    List<TableIdentifier> tables = ErdModelBuilder.retrieveTables(con, null, "PUBLIC");
    assertEquals(5, tables.size());
    // sorted by name
    assertEquals("BASE", tables.get(0).getRawTableName().toUpperCase());
    assertEquals("LONELY", tables.get(4).getRawTableName().toUpperCase());
  }

  @Test
  public void testBuildFullSchema()
    throws Exception
  {
    WbConnection con = createDb();
    List<TableIdentifier> tables = ErdModelBuilder.retrieveTables(con, null, "PUBLIC");
    ErdModel model = new ErdModelBuilder(con).build(tables);
    assertNotNull(model);
    assertEquals(5, model.getTables().size());
    assertEquals(3, model.getRelations().size());

    ErdTable base = find(model, "base");
    assertNotNull(base);
    assertFalse(base.isExternal());
    assertEquals(3, base.getColumns().size());
    assertTrue(base.findColumn("id1").isPrimaryKey());
    assertTrue(base.findColumn("id2").isPrimaryKey());
    assertFalse(base.findColumn("name").isPrimaryKey());
    assertNotNull(base.findColumn("name").getType());
    assertTrue(base.findColumn("name").getType().contains("50"), base.findColumn("name").getType());

    // a composite foreign key must be one relation with two column pairs
    ErdRelation childBase = findRelation(model, "fk_child_base");
    assertNotNull(childBase);
    assertEquals("child", childBase.getChild().getName().toLowerCase());
    assertEquals("base", childBase.getParent().getName().toLowerCase());
    assertEquals(2, childBase.getChildColumns().size());
    assertEquals(2, childBase.getParentColumns().size());
    assertEquals("base_id1", childBase.getChildColumns().get(0).toLowerCase());
    assertEquals("id1", childBase.getParentColumns().get(0).toLowerCase());
    assertEquals("base_id2", childBase.getChildColumns().get(1).toLowerCase());
    assertEquals("id2", childBase.getParentColumns().get(1).toLowerCase());

    ErdTable child = find(model, "child");
    assertTrue(child.findColumn("base_id1").isForeignKey());
    assertTrue(child.findColumn("base_id2").isForeignKey());
    assertFalse(child.findColumn("id").isForeignKey());

    ErdTable grand = find(model, "grandchild");
    assertTrue(grand.findColumn("child_id").isForeignKey());
    assertFalse(grand.findColumn("other_id").isForeignKey());
    assertFalse(grand.findColumn("other_id").isKeyColumn());

    ErdRelation boss = findRelation(model, "fk_boss");
    assertNotNull(boss);
    assertTrue(boss.isSelfReference());

    ErdTable lonely = find(model, "lonely");
    assertTrue(model.getRelations(lonely).isEmpty());
  }

  @Test
  public void testReferencedTablesAreAddedAsExternal()
    throws Exception
  {
    WbConnection con = createDb();
    ErdModel model = new ErdModelBuilder(con).build(asList(con, "GRANDCHILD"));
    assertNotNull(model);
    assertEquals(2, model.getTables().size());
    assertFalse(find(model, "grandchild").isExternal());

    ErdTable child = find(model, "child");
    assertNotNull(child);
    assertTrue(child.isExternal());
    // the foreign keys of an external table are not followed
    assertNull(find(model, "base"));
    assertEquals(1, model.getRelations().size());
  }

  @Test
  public void testWithoutReferencedTables()
    throws Exception
  {
    WbConnection con = createDb();
    ErdModelBuilder builder = new ErdModelBuilder(con);
    builder.setIncludeReferencedTables(false);
    ErdModel model = builder.build(asList(con, "GRANDCHILD", "LONELY"));
    assertNotNull(model);
    assertEquals(2, model.getTables().size());
    assertTrue(model.getRelations().isEmpty());
    assertNull(find(model, "child"));
  }

  @Test
  public void testSelection()
    throws Exception
  {
    WbConnection con = createDb();
    ErdModel model = new ErdModelBuilder(con).build(asList(con, "CHILD", "BASE"));
    assertNotNull(model);
    assertEquals(2, model.getTables().size(), model.getTables().toString());
    assertEquals(1, model.getRelations().size());
    assertNull(find(model, "grandchild"));
  }

  @Test
  public void testCancel()
    throws Exception
  {
    WbConnection con = createDb();
    ErdModelBuilder builder = new ErdModelBuilder(con);
    assertFalse(builder.isCancelled());
    builder.cancel();
    assertTrue(builder.isCancelled());
    assertNull(builder.build(asList(con, "BASE", "CHILD")));
  }

  @Test
  public void testLayoutOfRealModel()
    throws Exception
  {
    WbConnection con = createDb();
    ErdModel model = new ErdModelBuilder(con).build(ErdModelBuilder.retrieveTables(con, null, "PUBLIC"));
    ErdCanvas canvas = new ErdCanvas();
    canvas.setModel(model);

    ErdTable base = find(model, "base");
    ErdTable child = find(model, "child");
    ErdTable grand = find(model, "grandchild");
    assertTrue(base.getWidth() > 0);
    assertTrue(base.getHeight() > 0);
    assertTrue(base.getY() < child.getY());
    assertTrue(child.getY() < grand.getY());
  }
}
