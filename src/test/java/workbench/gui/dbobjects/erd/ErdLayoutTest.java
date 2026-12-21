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
import java.util.ArrayList;
import java.util.List;

import workbench.WbTestCase;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ErdLayoutTest
  extends WbTestCase
{
  public ErdLayoutTest()
  {
    super("ErdLayoutTest");
  }

  private ErdTable table(ErdModel model, String name)
  {
    ErdTable tbl = new ErdTable(name, name, name, false);
    tbl.setSize(120, 80);
    model.addTable(tbl);
    return tbl;
  }

  private void reference(ErdModel model, ErdTable child, ErdTable parent)
  {
    ErdRelation rel = new ErdRelation("fk_" + child.getName() + "_" + parent.getName(), child, parent);
    rel.addColumns("id", "id");
    model.addRelation(rel);
  }

  private void assertNoOverlap(ErdModel model)
  {
    List<ErdTable> tables = model.getTables();
    for (int i = 0; i < tables.size(); i++)
    {
      for (int j = i + 1; j < tables.size(); j++)
      {
        Rectangle2D a = tables.get(i).getBounds();
        Rectangle2D b = tables.get(j).getBounds();
        assertFalse(a.intersects(b), tables.get(i) + " overlaps " + tables.get(j));
      }
    }
  }

  @Test
  public void testEmptyModel()
  {
    ErdModel model = new ErdModel();
    new ErdLayout().layout(model);
    assertTrue(model.isEmpty());
  }

  @Test
  public void testTablesDoNotTouchTheEdge()
  {
    ErdModel model = new ErdModel();
    ErdTable country = table(model, "country");
    ErdTable city = table(model, "city");
    ErdTable lonely = table(model, "lonely");
    reference(model, city, country);

    new ErdLayout().layout(model);

    for (ErdTable tbl : model.getTables())
    {
      assertTrue(tbl.getX() >= ErdLayout.ORIGIN, tbl + " is too close to the left edge");
      assertTrue(tbl.getY() >= ErdLayout.ORIGIN, tbl + " is too close to the upper edge");
    }
    assertNotNull(lonely);
  }

  @Test
  public void testParentsAreAboveChildren()
  {
    ErdModel model = new ErdModel();
    ErdTable country = table(model, "country");
    ErdTable city = table(model, "city");
    ErdTable street = table(model, "street");
    ErdTable person = table(model, "person");
    reference(model, city, country);
    reference(model, street, city);
    reference(model, person, street);

    new ErdLayout().layout(model);

    assertTrue(country.getY() < city.getY());
    assertTrue(city.getY() < street.getY());
    assertTrue(street.getY() < person.getY());
    assertNoOverlap(model);
  }

  @Test
  public void testSiblingsShareLayer()
  {
    ErdModel model = new ErdModel();
    ErdTable base = table(model, "base");
    ErdTable a = table(model, "a");
    ErdTable b = table(model, "b");
    ErdTable c = table(model, "c");
    reference(model, a, base);
    reference(model, b, base);
    reference(model, c, base);

    new ErdLayout().layout(model);

    assertEquals(a.getY(), b.getY(), 0.001);
    assertEquals(b.getY(), c.getY(), 0.001);
    assertTrue(base.getY() < a.getY());
    assertNoOverlap(model);
  }

  @Test
  public void testChildBelowAllParents()
  {
    // "item" references a table in the first and a table in the second layer
    ErdModel model = new ErdModel();
    ErdTable customer = table(model, "customer");
    ErdTable orders = table(model, "orders");
    ErdTable product = table(model, "product");
    ErdTable item = table(model, "item");
    reference(model, orders, customer);
    reference(model, item, orders);
    reference(model, item, product);

    new ErdLayout().layout(model);

    assertTrue(item.getY() > orders.getY());
    assertTrue(item.getY() > product.getY());
    assertTrue(orders.getY() > customer.getY());
    assertNoOverlap(model);
  }

  @Test
  public void testCycleDoesNotHang()
  {
    ErdModel model = new ErdModel();
    ErdTable a = table(model, "a");
    ErdTable b = table(model, "b");
    ErdTable c = table(model, "c");
    reference(model, a, b);
    reference(model, b, c);
    reference(model, c, a);

    new ErdLayout().layout(model);

    assertNoOverlap(model);
    for (ErdTable tbl : model.getTables())
    {
      assertFalse(Double.isNaN(tbl.getX()));
      assertFalse(Double.isNaN(tbl.getY()));
    }
  }

  @Test
  public void testSelfReference()
  {
    ErdModel model = new ErdModel();
    ErdTable employee = table(model, "employee");
    ErdTable dept = table(model, "dept");
    reference(model, employee, employee);
    reference(model, employee, dept);

    new ErdLayout().layout(model);

    assertTrue(dept.getY() < employee.getY());
    assertNoOverlap(model);
  }

  @Test
  public void testIsolatedTablesAndGroups()
  {
    ErdModel model = new ErdModel();
    ErdTable a = table(model, "a");
    ErdTable b = table(model, "b");
    table(model, "lonely1");
    table(model, "lonely2");
    ErdTable x = table(model, "x");
    ErdTable y = table(model, "y");
    reference(model, b, a);
    reference(model, y, x);

    new ErdLayout().layout(model);

    assertNoOverlap(model);
    assertTrue(a.getY() < b.getY());
    assertTrue(x.getY() < y.getY());
    for (ErdTable tbl : model.getTables())
    {
      assertTrue(tbl.getX() >= 0);
      assertTrue(tbl.getY() >= 0);
    }
  }

  @Test
  public void testManyTablesAreNotInOneRow()
  {
    ErdModel model = new ErdModel();
    for (int i = 0; i < 40; i++)
    {
      table(model, "t" + i);
    }

    new ErdLayout().layout(model);

    assertNoOverlap(model);
    Rectangle2D bounds = model.getBounds();
    // 40 tables of 120x80 in a single row would be far wider than high
    assertTrue(bounds.getWidth() < bounds.getHeight() * 6, "bounds: " + bounds);
  }

  @Test
  public void testLayoutIsDeterministic()
  {
    List<List<Double>> runs = new ArrayList<>();
    for (int run = 0; run < 2; run++)
    {
      ErdModel model = new ErdModel();
      ErdTable root = table(model, "root");
      for (int i = 0; i < 6; i++)
      {
        ErdTable child = table(model, "child" + i);
        reference(model, child, root);
        ErdTable detail = table(model, "detail" + i);
        reference(model, detail, child);
        if (i > 0) reference(model, detail, model.findTable("child" + (i - 1)));
      }
      new ErdLayout().layout(model);

      List<Double> positions = new ArrayList<>();
      for (ErdTable tbl : model.getTables())
      {
        positions.add(tbl.getX());
        positions.add(tbl.getY());
      }
      runs.add(positions);
    }
    assertEquals(runs.get(0), runs.get(1));
  }
}
