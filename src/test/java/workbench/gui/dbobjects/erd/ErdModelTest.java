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

import java.awt.geom.Rectangle2D;

import workbench.WbTestCase;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ErdModelTest
  extends WbTestCase
{
  public ErdModelTest()
  {
    super("ErdModelTest");
  }

  @Test
  public void testCreateKey()
  {
    assertEquals(ErdTable.createKey(null, "Public", "Person"), ErdTable.createKey(null, "public", "PERSON"));
    // the catalog is ignored if a schema is present
    assertEquals(ErdTable.createKey("db1", "public", "person"), ErdTable.createKey(null, "public", "person"));
    assertNotEquals(ErdTable.createKey(null, "a", "person"), ErdTable.createKey(null, "b", "person"));
    assertEquals(ErdTable.createKey("db1", null, "person"), ErdTable.createKey("DB1", "", "person"));
  }

  @Test
  public void testRelationMarksForeignKeyColumns()
  {
    ErdModel model = new ErdModel();
    ErdTable parent = new ErdTable("parent", "parent", "parent", false);
    parent.addColumn(new ErdColumn("id", "INTEGER", true));
    ErdTable child = new ErdTable("child", "child", "child", false);
    child.addColumn(new ErdColumn("id", "INTEGER", true));
    child.addColumn(new ErdColumn("parent_id", "INTEGER", false));
    child.addColumn(new ErdColumn("note", "VARCHAR(20)", false));
    model.addTable(parent);
    model.addTable(child);

    ErdRelation rel = new ErdRelation("fk_child_parent", child, parent);
    rel.addColumns("parent_id", "id");
    model.addRelation(rel);

    assertTrue(child.findColumn("parent_id").isForeignKey());
    assertTrue(child.findColumn("parent_id").isKeyColumn());
    assertFalse(child.findColumn("note").isKeyColumn());
    assertTrue(child.findColumn("id").isKeyColumn());
    assertFalse(parent.findColumn("id").isForeignKey());
    assertEquals(1, child.indexOfColumn("PARENT_ID"));

    assertEquals(1, model.getRelations(parent).size());
    assertEquals(1, model.getRelations(child).size());
    assertFalse(rel.isSelfReference());
    assertSame(child, rel.getChild());
    assertSame(parent, rel.getParent());
  }

  @Test
  public void testSelfReference()
  {
    ErdTable tbl = new ErdTable("emp", "emp", "emp", false);
    ErdRelation rel = new ErdRelation("fk_boss", tbl, tbl);
    assertTrue(rel.isSelfReference());
  }

  @Test
  public void testBounds()
  {
    ErdModel model = new ErdModel();
    ErdTable a = new ErdTable("a", "a", "a", false);
    a.setLocation(10, 20);
    a.setSize(100, 50);
    ErdTable b = new ErdTable("b", "b", "b", false);
    b.setLocation(200, 100);
    b.setSize(100, 50);
    model.addTable(a);
    model.addTable(b);

    Rectangle2D bounds = model.getBounds();
    assertEquals(10, bounds.getMinX(), 0.001);
    assertEquals(20, bounds.getMinY(), 0.001);
    assertEquals(300, bounds.getMaxX(), 0.001);
    assertEquals(150, bounds.getMaxY(), 0.001);
  }
}
