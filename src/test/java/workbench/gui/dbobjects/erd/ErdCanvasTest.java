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

import java.awt.Dimension;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;

import javax.imageio.ImageIO;

import workbench.WbTestCase;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ErdCanvasTest
  extends WbTestCase
{
  public ErdCanvasTest()
  {
    super("ErdCanvasTest");
  }

  private ErdModel createModel()
  {
    ErdModel model = new ErdModel();
    ErdTable customer = new ErdTable("customer", "customer", "public.customer", false);
    customer.addColumn(new ErdColumn("id", "INTEGER", true));
    customer.addColumn(new ErdColumn("name", "VARCHAR(100)", false));
    customer.addColumn(new ErdColumn("note", "TEXT", false));
    ErdTable orders = new ErdTable("orders", "orders", "public.orders", false);
    orders.addColumn(new ErdColumn("id", "INTEGER", true));
    orders.addColumn(new ErdColumn("customer_id", "INTEGER", false));
    orders.addColumn(new ErdColumn("amount", "NUMERIC(10,2)", false));
    ErdTable external = new ErdTable("country", "country", "public.country", true);
    external.addColumn(new ErdColumn("code", "CHAR(2)", true));
    model.addTable(customer);
    model.addTable(orders);
    model.addTable(external);

    ErdRelation rel = new ErdRelation("fk_orders_customer", orders, customer);
    rel.addColumns("customer_id", "id");
    model.addRelation(rel);
    return model;
  }

  private boolean hasContent(BufferedImage img)
  {
    int first = img.getRGB(0, 0);
    for (int y = 0; y < img.getHeight(); y++)
    {
      for (int x = 0; x < img.getWidth(); x++)
      {
        if (img.getRGB(x, y) != first) return true;
      }
    }
    return false;
  }

  @Test
  public void testShortType()
  {
    assertEquals("varchar(60)", ErdCanvas.shortType("CHARACTER VARYING(60)"));
    assertEquals("char(3)", ErdCanvas.shortType("CHARACTER(3)"));
    assertEquals("int", ErdCanvas.shortType("INTEGER"));
    assertEquals("bigint", ErdCanvas.shortType("BIGINT"));
    assertEquals("numeric(12,2)", ErdCanvas.shortType("NUMERIC(12,2)"));
    assertEquals("double", ErdCanvas.shortType("DOUBLE PRECISION"));
    assertEquals("timestamp", ErdCanvas.shortType("TIMESTAMP WITHOUT TIME ZONE"));
    assertEquals("timestamptz", ErdCanvas.shortType("TIMESTAMP WITH TIME ZONE"));
    assertEquals("nvarchar(20)", ErdCanvas.shortType("NATIONAL CHARACTER VARYING(20)"));
    assertEquals("", ErdCanvas.shortType(null));
  }

  @Test
  public void testRenderEmptyModel()
  {
    ErdCanvas canvas = new ErdCanvas();
    // there is nothing to draw for an empty model
    assertNull(canvas.renderToImage(1.0));
  }

  @Test
  public void testRender()
  {
    ErdCanvas canvas = new ErdCanvas();
    canvas.setModel(createModel());

    BufferedImage img1 = canvas.renderToImage(1.0);
    assertNotNull(img1);
    assertTrue(hasContent(img1));

    BufferedImage img2 = canvas.renderToImage(2.0);
    assertEquals(img1.getWidth() * 2, img2.getWidth(), 2);
    assertEquals(img1.getHeight() * 2, img2.getHeight(), 2);
    assertTrue(hasContent(img2));
  }

  @Test
  public void testKeyColumnsOnlyMakesTablesSmaller()
  {
    ErdCanvas canvas = new ErdCanvas();
    ErdModel model = createModel();
    canvas.setModel(model);
    double full = model.findTable("customer").getHeight();
    assertTrue(full > 0);

    canvas.setKeyColumnsOnly(true);
    assertTrue(canvas.isKeyColumnsOnly());
    double reduced = model.findTable("customer").getHeight();
    assertTrue(reduced < full, "reduced=" + reduced + ", full=" + full);

    canvas.setKeyColumnsOnly(false);
    assertEquals(full, model.findTable("customer").getHeight(), 0.001);
  }

  @Test
  public void testZoomIsLimited()
  {
    ErdCanvas canvas = new ErdCanvas();
    canvas.setModel(createModel());
    assertEquals(1.0, canvas.getZoom(), 0.0001);

    canvas.setZoom(0.5);
    assertEquals(0.5, canvas.getZoom(), 0.0001);

    canvas.setZoom(100);
    assertEquals(ErdCanvas.MAX_ZOOM, canvas.getZoom(), 0.0001);

    canvas.setZoom(0.0001);
    assertEquals(ErdCanvas.MIN_ZOOM, canvas.getZoom(), 0.0001);
  }

  @Test
  public void testZoomFiresPropertyChange()
  {
    ErdCanvas canvas = new ErdCanvas();
    canvas.setModel(createModel());
    final double[] received = new double[] { -1 };
    canvas.addPropertyChangeListener(ErdCanvas.PROP_ZOOM, evt -> received[0] = ((Number)evt.getNewValue()).doubleValue());
    canvas.setZoom(2.0);
    assertEquals(2.0, received[0], 0.0001);
  }

  @Test
  public void testFitZoom()
  {
    ErdCanvas canvas = new ErdCanvas();
    ErdModel model = createModel();
    canvas.setModel(model);

    double huge = canvas.calculateFitZoom(new Dimension(100000, 100000));
    assertTrue(huge <= ErdCanvas.MAX_ZOOM);
    double small = canvas.calculateFitZoom(new Dimension(150, 150));
    assertTrue(small < 1.0, "small=" + small);
    assertTrue(small >= ErdCanvas.MIN_ZOOM);
  }

  @Test
  public void testHitTesting()
  {
    ErdCanvas canvas = new ErdCanvas();
    ErdModel model = createModel();
    canvas.setModel(model);

    for (ErdTable tbl : model.getTables())
    {
      assertSame(tbl, canvas.tableAt(new Point2D.Double(tbl.getCenterX(), tbl.getCenterY())));
    }
    assertNull(canvas.tableAt(new Point2D.Double(-5000, -5000)));
  }

  private ErdTable chainTable(ErdModel model, String name)
  {
    ErdTable tbl = new ErdTable(name, name, name, false);
    tbl.addColumn(new ErdColumn("id", "INTEGER", true));
    tbl.addColumn(new ErdColumn("ref_id", "INTEGER", false));
    model.addTable(tbl);
    return tbl;
  }

  private ErdRelation chainRelation(ErdModel model, ErdTable child, ErdTable parent)
  {
    ErdRelation rel = new ErdRelation("fk_" + child.getName() + "_" + parent.getName(), child, parent);
    rel.addColumns("ref_id", "id");
    model.addRelation(rel);
    return rel;
  }

  @Test
  public void testLinesDoNotCrossOtherTables()
  {
    // a chain of tables, plus a relation from the last to the first table,
    // which spans all the rows in between
    ErdModel model = new ErdModel();
    ErdTable t1 = chainTable(model, "t1");
    ErdTable t2 = chainTable(model, "t2");
    ErdTable t3 = chainTable(model, "t3");
    ErdTable t4 = chainTable(model, "t4");
    chainRelation(model, t2, t1);
    chainRelation(model, t3, t2);
    chainRelation(model, t4, t3);
    ErdRelation longRelation = chainRelation(model, t4, t1);

    ErdCanvas canvas = new ErdCanvas();
    canvas.setModel(model);

    assertTrue(t1.getY() < t2.getY());
    assertTrue(t3.getY() < t4.getY());

    for (ErdRelation rel : model.getRelations())
    {
      List<Point2D> route = canvas.getRoute(rel);
      assertNotNull(route);
      assertTrue(route.size() >= 4);

      // the line starts at the table with the foreign key and ends at the referenced table
      assertTrue(rel.getChild().getBounds().contains(route.get(0).getX(), route.get(0).getY() + (route.get(0).getY() <= rel.getChild().getY() ? 1 : -1)));
      assertTrue(rel.getParent().getBounds().contains(route.get(route.size() - 1).getX(), route.get(route.size() - 1).getY() + (route.get(route.size() - 1).getY() <= rel.getParent().getY() ? 1 : -1)));

      for (ErdTable tbl : model.getTables())
      {
        if (tbl == rel.getChild() || tbl == rel.getParent()) continue;
        Rectangle2D area = tbl.getBounds();
        for (int i = 0; i < route.size() - 1; i++)
        {
          Point2D p1 = route.get(i);
          Point2D p2 = route.get(i + 1);
          assertFalse(area.intersectsLine(p1.getX(), p1.getY(), p2.getX(), p2.getY()),
            rel + " crosses " + tbl);
        }
      }
    }

    // a relation between neighbors is a simple line with three segments, the long one needs a detour
    assertEquals(4, canvas.getRoute(model.getRelations().get(0)).size());
    assertTrue(canvas.getRoute(longRelation).size() > 4);
  }

  @Test
  public void testWriteImage()
    throws Exception
  {
    ErdCanvas canvas = new ErdCanvas();
    canvas.setModel(createModel());
    BufferedImage img = canvas.renderToImage(1.0);

    File png = new File(getTestUtil().getBaseDir(), "erd.png");
    ErdPanel.writeImage(img, png);
    assertTrue(png.exists());
    assertTrue(png.length() > 0);
    BufferedImage read = ImageIO.read(png);
    assertNotNull(read);
    assertEquals(img.getWidth(), read.getWidth());
    assertEquals(img.getHeight(), read.getHeight());

    File jpg = new File(getTestUtil().getBaseDir(), "erd.jpg");
    ErdPanel.writeImage(img, jpg);
    assertTrue(jpg.exists());
    BufferedImage readJpg = ImageIO.read(jpg);
    assertNotNull(readJpg);
    assertEquals(img.getWidth(), readJpg.getWidth());
  }
}
