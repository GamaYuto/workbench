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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JComponent;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import javax.swing.ToolTipManager;
import javax.swing.UIManager;

/**
 * A component that draws the tables and foreign keys of an {@link ErdModel}.
 *
 * Tables can be moved with the mouse, the diagram can be zoomed (Ctrl + mouse wheel)
 * and can be rendered into an image.
 *
 * @see ErdPanel
 */
public class ErdCanvas
  extends JComponent
{
  public static final String PROP_ZOOM = "zoom";
  public static final double MIN_ZOOM = 0.1;
  public static final double MAX_ZOOM = 4.0;

  private static final double MARGIN = 30;
  private static final double CELL_PADDING_X = 8;
  private static final double HEADER_PADDING_Y = 5;
  private static final double MIN_TABLE_WIDTH = 140;
  private static final double MAX_TABLE_WIDTH = 420;
  private static final double COLUMN_GAP = 16;
  private static final double MIN_ROUTE_GAP = 12;
  private static final double CHANNEL_OFFSET = 16;
  private static final int MAX_IMAGE_SIZE = 12000;

  private ErdModel model = new ErdModel();
  private final ErdLayout layout = new ErdLayout();
  private double zoom = 1.0;
  private boolean keyColumnsOnly;

  private Font headerFont;
  private Font nameFont;
  private Font typeFont;
  private double rowHeight;
  private double headerHeight;

  private Map<ErdRelation, List<Point2D>> routes;
  private ErdTable hoverTable;
  private ErdTable dragTable;
  private Point2D dragOffset;

  public ErdCanvas()
  {
    setOpaque(true);
    setFocusable(true);
    ToolTipManager.sharedInstance().registerComponent(this);

    MouseAdapter mouse = new MouseAdapter()
    {
      @Override
      public void mousePressed(MouseEvent e)
      {
        requestFocusInWindow();
        ErdTable table = tableAt(toModel(e.getPoint()));
        if (table != null && SwingUtilities.isLeftMouseButton(e))
        {
          Point2D p = toModel(e.getPoint());
          dragTable = table;
          dragOffset = new Point2D.Double(p.getX() - table.getX(), p.getY() - table.getY());
          setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
        }
      }

      @Override
      public void mouseDragged(MouseEvent e)
      {
        if (dragTable == null) return;
        Point2D p = toModel(e.getPoint());
        dragTable.setLocation(Math.max(0, p.getX() - dragOffset.getX()), Math.max(0, p.getY() - dragOffset.getY()));
        routes = null;
        repaint();
      }

      @Override
      public void mouseReleased(MouseEvent e)
      {
        if (dragTable != null)
        {
          dragTable = null;
          setCursor(Cursor.getDefaultCursor());
          updateSize();
        }
      }

      @Override
      public void mouseMoved(MouseEvent e)
      {
        ErdTable table = tableAt(toModel(e.getPoint()));
        if (table != hoverTable)
        {
          hoverTable = table;
          repaint();
        }
      }

      @Override
      public void mouseExited(MouseEvent e)
      {
        if (hoverTable != null && dragTable == null)
        {
          hoverTable = null;
          repaint();
        }
      }

      @Override
      public void mouseWheelMoved(MouseWheelEvent e)
      {
        if (e.isControlDown())
        {
          double factor = e.getPreciseWheelRotation() < 0 ? 1.1 : 1 / 1.1;
          setZoom(zoom * factor, e.getPoint());
        }
        else if (getParent() != null)
        {
          // pass the event on, so that the scrollpane can scroll
          getParent().dispatchEvent(SwingUtilities.convertMouseEvent(ErdCanvas.this, e, getParent()));
        }
      }
    };
    addMouseListener(mouse);
    addMouseMotionListener(mouse);
    addMouseWheelListener(mouse);
  }

  // <editor-fold defaultstate="collapsed" desc="Model and layout">
  public ErdModel getModel()
  {
    return model;
  }

  /**
   * Sets a new model and arranges the tables.
   */
  public void setModel(ErdModel newModel)
  {
    this.model = newModel == null ? new ErdModel() : newModel;
    this.hoverTable = null;
    relayout();
  }

  public boolean isKeyColumnsOnly()
  {
    return keyColumnsOnly;
  }

  /**
   * If set to true, only the columns that are part of a primary or foreign key are displayed.
   */
  public void setKeyColumnsOnly(boolean flag)
  {
    if (this.keyColumnsOnly == flag) return;
    this.keyColumnsOnly = flag;
    relayout();
  }

  /**
   * Calculates the size of all tables and arranges them automatically.
   */
  public void relayout()
  {
    measureTables();
    layout.layout(model);
    routes = null;
    updateSize();
    repaint();
  }

  private void initFonts()
  {
    if (nameFont != null) return;
    Font base = UIManager.getFont("Table.font");
    if (base == null) base = UIManager.getFont("Label.font");
    if (base == null) base = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
    nameFont = base.deriveFont(Font.PLAIN);
    headerFont = base.deriveFont(Font.BOLD);
    typeFont = base.deriveFont(Font.ITALIC, Math.max(8f, base.getSize2D() - 1f));
  }

  private static Graphics2D createMeasureGraphics()
  {
    BufferedImage img = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
    Graphics2D g = img.createGraphics();
    applyHints(g);
    return g;
  }

  private static void applyHints(Graphics2D g)
  {
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
  }

  private List<ErdColumn> getVisibleColumns(ErdTable table)
  {
    if (!keyColumnsOnly) return table.getColumns();
    List<ErdColumn> result = new ArrayList<>();
    for (ErdColumn col : table.getColumns())
    {
      if (col.isKeyColumn()) result.add(col);
    }
    return result;
  }

  private void measureTables()
  {
    initFonts();
    Graphics2D g = createMeasureGraphics();
    try
    {
      FontMetrics nameMetrics = g.getFontMetrics(nameFont);
      FontMetrics headerMetrics = g.getFontMetrics(headerFont);
      FontMetrics typeMetrics = g.getFontMetrics(typeFont);

      rowHeight = nameMetrics.getHeight() + 3;
      headerHeight = headerMetrics.getHeight() + 2 * HEADER_PADDING_Y;
      double markerWidth = nameMetrics.stringWidth("PK ") + 4;

      for (ErdTable table : model.getTables())
      {
        double width = headerMetrics.stringWidth(table.getName()) + 2 * CELL_PADDING_X;
        List<ErdColumn> columns = getVisibleColumns(table);
        for (ErdColumn col : columns)
        {
          double w = markerWidth + nameMetrics.stringWidth(col.getName()) + COLUMN_GAP + typeMetrics.stringWidth(col.getType()) + 2 * CELL_PADDING_X;
          width = Math.max(width, w);
        }
        width = Math.min(MAX_TABLE_WIDTH, Math.max(MIN_TABLE_WIDTH, Math.ceil(width)));
        double height = headerHeight + columns.size() * rowHeight + (columns.isEmpty() ? 0 : 6);
        table.setSize(width, Math.ceil(height));
      }
    }
    finally
    {
      g.dispose();
    }
  }
  // </editor-fold>

  // <editor-fold defaultstate="collapsed" desc="Zoom">
  public double getZoom()
  {
    return zoom;
  }

  public void setZoom(double newZoom)
  {
    setZoom(newZoom, null);
  }

  /**
   * Changes the zoom factor and tries to keep the point under the mouse (in component coordinates) at the same position.
   */
  public void setZoom(double newZoom, Point anchor)
  {
    double z = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, newZoom));
    if (Math.abs(z - zoom) < 0.0001) return;

    double old = zoom;
    Point2D anchorModel = anchor == null ? null : toModel(anchor);
    zoom = z;
    updateSize();

    JViewport viewport = (JViewport)SwingUtilities.getAncestorOfClass(JViewport.class, this);
    if (viewport != null && anchor != null && anchorModel != null)
    {
      Point view = viewport.getViewPosition();
      int newX = (int)Math.round(anchorModel.getX() * zoom - (anchor.x - view.x));
      int newY = (int)Math.round(anchorModel.getY() * zoom - (anchor.y - view.y));
      viewport.setViewPosition(new Point(Math.max(0, newX), Math.max(0, newY)));
    }
    repaint();
    firePropertyChange(PROP_ZOOM, old, zoom);
  }

  /**
   * Calculates the zoom factor that is needed to display the complete diagram in the given area.
   */
  public double calculateFitZoom(Dimension available)
  {
    Rectangle2D bounds = model.getBounds();
    if (bounds.getWidth() <= 0 || bounds.getHeight() <= 0) return 1.0;
    double zx = available.getWidth() / (bounds.getMaxX() + MARGIN);
    double zy = available.getHeight() / (bounds.getMaxY() + MARGIN);
    return Math.max(MIN_ZOOM, Math.min(1.0, Math.min(zx, zy)));
  }

  private void updateSize()
  {
    Rectangle2D bounds = model.getBounds();
    setPreferredSize(new Dimension((int)Math.ceil((bounds.getMaxX() + MARGIN) * zoom), (int)Math.ceil((bounds.getMaxY() + MARGIN) * zoom)));
    revalidate();
    repaint();
  }

  private Point2D toModel(Point p)
  {
    return new Point2D.Double(p.x / zoom, p.y / zoom);
  }
  // </editor-fold>

  // <editor-fold defaultstate="collapsed" desc="Hit testing">
  /**
   * Returns the table at the given position (in model coordinates), or null.
   */
  public ErdTable tableAt(Point2D modelPoint)
  {
    List<ErdTable> tables = model.getTables();
    // the table that is painted last is on top
    for (int i=tables.size() - 1; i >= 0; i--)
    {
      if (tables.get(i).getBounds().contains(modelPoint)) return tables.get(i);
    }
    return null;
  }

  /**
   * Returns the foreign key near the given position (in model coordinates), or null.
   */
  public ErdRelation relationAt(Point2D modelPoint)
  {
    double tolerance = Math.max(3, 4 / zoom);
    for (Map.Entry<ErdRelation, List<Point2D>> entry : getRoutes().entrySet())
    {
      List<Point2D> points = entry.getValue();
      for (int i=0; i < points.size() - 1; i++)
      {
        Line2D segment = new Line2D.Double(points.get(i), points.get(i + 1));
        if (segment.ptSegDist(modelPoint) <= tolerance) return entry.getKey();
      }
    }
    return null;
  }

  @Override
  public String getToolTipText(MouseEvent event)
  {
    Point2D p = toModel(event.getPoint());
    ErdTable table = tableAt(p);
    if (table != null)
    {
      return table.getQualifiedName();
    }
    ErdRelation rel = relationAt(p);
    return rel == null ? null : rel.getDescription();
  }
  // </editor-fold>

  // <editor-fold defaultstate="collapsed" desc="Lines between the tables">
  private Map<ErdRelation, List<Point2D>> getRoutes()
  {
    if (routes == null)
    {
      routes = calculateRoutes();
    }
    return routes;
  }

  /**
   * Returns the points of the line that is drawn for the relation (the first point is on the table with the foreign key).
   */
  List<Point2D> getRoute(ErdRelation relation)
  {
    return getRoutes().get(relation);
  }

  private double columnY(ErdTable table, String columnName)
  {
    List<ErdColumn> visible = getVisibleColumns(table);
    for (int i=0; i < visible.size(); i++)
    {
      if (visible.get(i).getName().equalsIgnoreCase(columnName))
      {
        return table.getY() + headerHeight + i * rowHeight + rowHeight / 2;
      }
    }
    return table.getY() + headerHeight / 2;
  }

  private Map<ErdRelation, List<Point2D>> calculateRoutes()
  {
    Map<ErdRelation, List<Point2D>> result = new HashMap<>();

    // First find out how many lines end on the top and the bottom edge of each table
    // so that the lines can be spread over the width of the table.
    Map<ErdTable, List<ErdRelation>> topEdge = new HashMap<>();
    Map<ErdTable, List<ErdRelation>> bottomEdge = new HashMap<>();
    for (ErdRelation rel : model.getRelations())
    {
      ErdTable child = rel.getChild();
      ErdTable parent = rel.getParent();
      if (rel.isSelfReference()) continue;
      if (child.getY() >= parent.getBounds().getMaxY() + MIN_ROUTE_GAP)
      {
        topEdge.computeIfAbsent(child, k -> new ArrayList<>()).add(rel);
        bottomEdge.computeIfAbsent(parent, k -> new ArrayList<>()).add(rel);
      }
      else if (parent.getY() >= child.getBounds().getMaxY() + MIN_ROUTE_GAP)
      {
        bottomEdge.computeIfAbsent(child, k -> new ArrayList<>()).add(rel);
        topEdge.computeIfAbsent(parent, k -> new ArrayList<>()).add(rel);
      }
    }

    int sideLoops = 0;
    for (ErdRelation rel : model.getRelations())
    {
      ErdTable child = rel.getChild();
      ErdTable parent = rel.getParent();
      Rectangle2D c = child.getBounds();
      Rectangle2D p = parent.getBounds();
      double cy = columnY(child, rel.getChildColumns().isEmpty() ? null : rel.getChildColumns().get(0));
      double py = columnY(parent, rel.getParentColumns().isEmpty() ? null : rel.getParentColumns().get(0));
      List<Point2D> points = new ArrayList<>(4);

      if (rel.isSelfReference())
      {
        double xo = c.getMaxX() + 24 + 6 * (sideLoops++ % 3);
        if (Math.abs(cy - py) < 1) py = cy + rowHeight;
        points.add(new Point2D.Double(c.getMaxX(), cy));
        points.add(new Point2D.Double(xo, cy));
        points.add(new Point2D.Double(xo, py));
        points.add(new Point2D.Double(c.getMaxX(), py));
      }
      else if (c.getY() >= p.getMaxY() + MIN_ROUTE_GAP)
      {
        // child below the parent
        double cx = spread(c, topEdge.get(child), rel);
        double px = spread(p, bottomEdge.get(parent), rel);
        points.addAll(routeBetween(parent, child, px, cx));
        // the first point must be the one of the table with the foreign key
        java.util.Collections.reverse(points);
      }
      else if (p.getY() >= c.getMaxY() + MIN_ROUTE_GAP)
      {
        // child above the parent
        double cx = spread(c, bottomEdge.get(child), rel);
        double px = spread(p, topEdge.get(parent), rel);
        points.addAll(routeBetween(child, parent, cx, px));
      }
      else if (c.getMaxX() + MIN_ROUTE_GAP <= p.getX())
      {
        double mx = (c.getMaxX() + p.getX()) / 2;
        points.add(new Point2D.Double(c.getMaxX(), cy));
        points.add(new Point2D.Double(mx, cy));
        points.add(new Point2D.Double(mx, py));
        points.add(new Point2D.Double(p.getX(), py));
      }
      else if (p.getMaxX() + MIN_ROUTE_GAP <= c.getX())
      {
        double mx = (p.getMaxX() + c.getX()) / 2;
        points.add(new Point2D.Double(c.getX(), cy));
        points.add(new Point2D.Double(mx, cy));
        points.add(new Point2D.Double(mx, py));
        points.add(new Point2D.Double(p.getMaxX(), py));
      }
      else
      {
        // the tables overlap horizontally and vertically: go around the right side
        double xo = Math.max(c.getMaxX(), p.getMaxX()) + 24 + 6 * (sideLoops++ % 3);
        points.add(new Point2D.Double(c.getMaxX(), cy));
        points.add(new Point2D.Double(xo, cy));
        points.add(new Point2D.Double(xo, py));
        points.add(new Point2D.Double(p.getMaxX(), py));
      }
      result.put(rel, points);
    }
    return result;
  }

  /**
   * Creates the route from the bottom edge of the upper table to the top edge of the lower table.
   *
   * Normally the line runs vertically, then horizontally in the middle of the gap between the tables, then vertically again.
   * If this would cross another table (because the tables are not in neighboring rows), the line is moved into a free
   * vertical channel between the tables, so that it does not run behind other tables.
   */
  private List<Point2D> routeBetween(ErdTable upperTable, ErdTable lowerTable, double upperX, double lowerX)
  {
    Rectangle2D upper = upperTable.getBounds();
    Rectangle2D lower = lowerTable.getBounds();
    double middle = (upper.getMaxY() + lower.getY()) / 2;
    List<Point2D> direct = new ArrayList<>(4);
    direct.add(new Point2D.Double(upperX, upper.getMaxY()));
    direct.add(new Point2D.Double(upperX, middle));
    direct.add(new Point2D.Double(lowerX, middle));
    direct.add(new Point2D.Double(lowerX, lower.getY()));
    if (!isBlocked(direct, upperTable, lowerTable)) return direct;

    double above = upper.getMaxY() + CHANNEL_OFFSET;
    double below = lower.getY() - CHANNEL_OFFSET;
    if (above >= below) return direct;

    // candidates for a vertical channel: left and right of each table
    List<Double> channels = new ArrayList<>();
    for (ErdTable table : model.getTables())
    {
      channels.add(table.getX() - CHANNEL_OFFSET);
      channels.add(table.getBounds().getMaxX() + CHANNEL_OFFSET);
    }
    channels.sort((x1, x2) -> Double.compare(Math.abs(x1 - upperX) + Math.abs(x1 - lowerX), Math.abs(x2 - upperX) + Math.abs(x2 - lowerX)));

    for (double channel : channels)
    {
      List<Point2D> route = new ArrayList<>(6);
      route.add(new Point2D.Double(upperX, upper.getMaxY()));
      route.add(new Point2D.Double(upperX, above));
      route.add(new Point2D.Double(channel, above));
      route.add(new Point2D.Double(channel, below));
      route.add(new Point2D.Double(lowerX, below));
      route.add(new Point2D.Double(lowerX, lower.getY()));
      if (!isBlocked(route, upperTable, lowerTable)) return route;
    }
    return direct;
  }

  /**
   * Checks if one of the line segments crosses a table (other than the two tables that are connected by the line).
   */
  private boolean isBlocked(List<Point2D> route, ErdTable from, ErdTable to)
  {
    for (ErdTable table : model.getTables())
    {
      if (table == from || table == to) continue;
      Rectangle2D area = table.getBounds();
      area.setRect(area.getX() - 3, area.getY() - 3, area.getWidth() + 6, area.getHeight() + 6);
      for (int i=0; i < route.size() - 1; i++)
      {
        Point2D p1 = route.get(i);
        Point2D p2 = route.get(i + 1);
        if (area.intersectsLine(p1.getX(), p1.getY(), p2.getX(), p2.getY())) return true;
      }
    }
    return false;
  }

  private double spread(Rectangle2D table, List<ErdRelation> onEdge, ErdRelation rel)
  {
    int count = onEdge == null ? 1 : onEdge.size();
    int index = onEdge == null ? 0 : Math.max(0, onEdge.indexOf(rel));
    return table.getX() + table.getWidth() * (index + 1) / (count + 1);
  }
  // </editor-fold>

  // <editor-fold defaultstate="collapsed" desc="Painting">

  /**
   * The colors that are used to draw the diagram.
   */
  private static class Palette
  {
    Color background;
    Color tableBackground;
    Color header;
    Color headerText;
    Color externalHeader;
    Color text;
    Color mutedText;
    Color border;
    Color line;
    Color highlight;
    Color key;

    static Palette light()
    {
      Palette p = new Palette();
      p.background = Color.WHITE;
      p.tableBackground = new Color(0xFAFAFA);
      p.header = new Color(0x3C6EA5);
      p.headerText = Color.WHITE;
      p.externalHeader = new Color(0x7F8C99);
      p.text = new Color(0x1F2328);
      p.mutedText = new Color(0x6A737D);
      p.border = new Color(0x8A94A0);
      p.line = new Color(0x5C6670);
      p.highlight = new Color(0xD9480F);
      p.key = new Color(0xB07A00);
      return p;
    }

    static Palette dark()
    {
      Palette p = new Palette();
      p.background = new Color(0x1E1F22);
      p.tableBackground = new Color(0x2B2D30);
      p.header = new Color(0x2F5F95);
      p.headerText = new Color(0xF0F3F6);
      p.externalHeader = new Color(0x55606B);
      p.text = new Color(0xDFE1E5);
      p.mutedText = new Color(0x8B949E);
      p.border = new Color(0x5A5D63);
      p.line = new Color(0x9AA4AF);
      p.highlight = new Color(0xFF8A4C);
      p.key = new Color(0xE0B040);
      return p;
    }
  }

  private Palette currentPalette()
  {
    Color bg = getBackground();
    if (bg == null) bg = UIManager.getColor("Panel.background");
    if (bg == null) return Palette.light();
    double luminance = 0.2126 * bg.getRed() + 0.7152 * bg.getGreen() + 0.0722 * bg.getBlue();
    Palette p = luminance < 110 ? Palette.dark() : Palette.light();
    return p;
  }

  @Override
  protected void paintComponent(Graphics g)
  {
    Graphics2D g2 = (Graphics2D)g.create();
    try
    {
      Palette palette = currentPalette();
      g2.setColor(palette.background);
      g2.fillRect(0, 0, getWidth(), getHeight());
      applyHints(g2);
      g2.scale(zoom, zoom);
      paintDiagram(g2, palette, hoverTable == null ? dragTable : hoverTable);
    }
    finally
    {
      g2.dispose();
    }
  }

  private void paintDiagram(Graphics2D g2, Palette palette, ErdTable highlighted)
  {
    initFonts();
    if (rowHeight == 0) measureTables();

    Map<ErdRelation, List<Point2D>> allRoutes = getRoutes();
    float lineWidth = 1.2f;
    for (ErdRelation rel : model.getRelations())
    {
      boolean emphasize = highlighted != null && (rel.getChild() == highlighted || rel.getParent() == highlighted);
      g2.setColor(emphasize ? palette.highlight : palette.line);
      g2.setStroke(new BasicStroke(emphasize ? lineWidth * 1.8f : lineWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
      drawRelation(g2, allRoutes.get(rel));
    }

    for (ErdTable table : model.getTables())
    {
      drawTable(g2, palette, table, table == highlighted);
    }
  }

  private void drawRelation(Graphics2D g2, List<Point2D> points)
  {
    if (points == null || points.size() < 2) return;
    for (int i=0; i < points.size() - 1; i++)
    {
      g2.draw(new Line2D.Double(points.get(i), points.get(i + 1)));
    }

    // "many" side (the table with the foreign key): crow's foot
    Point2D start = points.get(0);
    Point2D next = points.get(1);
    double[] d = direction(start, next);
    double apexX = start.getX() + d[0] * 11;
    double apexY = start.getY() + d[1] * 11;
    double px = -d[1] * 5;
    double py = d[0] * 5;
    g2.draw(new Line2D.Double(apexX, apexY, start.getX() + px, start.getY() + py));
    g2.draw(new Line2D.Double(apexX, apexY, start.getX(), start.getY()));
    g2.draw(new Line2D.Double(apexX, apexY, start.getX() - px, start.getY() - py));

    // "one" side (the referenced table): a bar
    Point2D end = points.get(points.size() - 1);
    Point2D before = points.get(points.size() - 2);
    double[] e = direction(end, before);
    double bx = end.getX() + e[0] * 8;
    double by = end.getY() + e[1] * 8;
    g2.draw(new Line2D.Double(bx - e[1] * 5, by + e[0] * 5, bx + e[1] * 5, by - e[0] * 5));
  }

  private double[] direction(Point2D from, Point2D to)
  {
    double dx = to.getX() - from.getX();
    double dy = to.getY() - from.getY();
    double len = Math.sqrt(dx * dx + dy * dy);
    if (len == 0) return new double[] { 1, 0 };
    return new double[] { dx / len, dy / len };
  }

  private void drawTable(Graphics2D g2, Palette palette, ErdTable table, boolean highlighted)
  {
    double x = table.getX();
    double y = table.getY();
    double w = table.getWidth();
    double h = table.getHeight();

    RoundRectangle2D outline = new RoundRectangle2D.Double(x, y, w, h, 8, 8);
    g2.setColor(palette.tableBackground);
    g2.fill(outline);

    // header
    g2.setClip(outline);
    g2.setColor(table.isExternal() ? palette.externalHeader : palette.header);
    g2.fill(new Rectangle2D.Double(x, y, w, headerHeight));
    g2.setClip(null);

    g2.setFont(headerFont);
    FontMetrics hm = g2.getFontMetrics();
    g2.setColor(palette.headerText);
    g2.drawString(fit(table.getName(), hm, w - 2 * CELL_PADDING_X), (float)(x + CELL_PADDING_X), (float)(y + HEADER_PADDING_Y + hm.getAscent()));

    g2.setFont(nameFont);
    FontMetrics nm = g2.getFontMetrics();
    FontMetrics tm = g2.getFontMetrics(typeFont);
    double markerWidth = nm.stringWidth("PK ") + 4;

    List<ErdColumn> columns = getVisibleColumns(table);
    double rowY = y + headerHeight;
    for (ErdColumn col : columns)
    {
      double baseline = rowY + (rowHeight - nm.getHeight()) / 2 + nm.getAscent();

      if (col.isPrimaryKey() || col.isForeignKey())
      {
        g2.setFont(nameFont);
        g2.setColor(palette.key);
        g2.drawString(col.isPrimaryKey() ? "PK" : "FK", (float)(x + CELL_PADDING_X), (float)baseline);
      }

      double typeWidth = tm.stringWidth(col.getType());
      double available = w - 2 * CELL_PADDING_X - markerWidth;
      double nameWidth = Math.min(nm.stringWidth(col.getName()), Math.max(20, available - typeWidth - COLUMN_GAP));

      g2.setFont(nameFont);
      g2.setColor(palette.text);
      g2.drawString(fit(col.getName(), nm, nameWidth), (float)(x + CELL_PADDING_X + markerWidth), (float)baseline);

      double typeSpace = available - nameWidth - COLUMN_GAP;
      if (typeSpace > 12)
      {
        g2.setFont(typeFont);
        g2.setColor(palette.mutedText);
        String type = fit(col.getType(), tm, typeSpace);
        g2.drawString(type, (float)(x + w - CELL_PADDING_X - tm.stringWidth(type)), (float)baseline);
      }
      rowY += rowHeight;
    }

    g2.setColor(highlighted ? palette.highlight : palette.border);
    g2.setStroke(new BasicStroke(highlighted ? 2f : 1f));
    g2.draw(outline);
  }

  /**
   * Shortens the text (adding an ellipsis) so that it fits into the given width.
   */
  private String fit(String text, FontMetrics fm, double width)
  {
    if (text == null) return "";
    if (fm.stringWidth(text) <= width) return text;
    String ellipsis = "...";
    int len = text.length();
    while (len > 1 && fm.stringWidth(text.substring(0, len)) + fm.stringWidth(ellipsis) > width)
    {
      len--;
    }
    return text.substring(0, len) + ellipsis;
  }
  // </editor-fold>

  /**
   * Renders the complete diagram into an image, independent of the current zoom and scroll position.
   *
   * The image always uses a light color scheme, so that it can be used in documents.
   * If the diagram would become too large, the scale is reduced.
   *
   * @param scale  the factor to magnify the diagram (e.g. 2 for a sharp image on high resolution displays)
   * @return the image, or null if there is nothing to draw
   */
  public BufferedImage renderToImage(double scale)
  {
    if (model.isEmpty()) return null;
    if (rowHeight == 0) measureTables();

    Rectangle2D bounds = model.getBounds();
    double modelWidth = bounds.getMaxX() + MARGIN;
    double modelHeight = bounds.getMaxY() + MARGIN;
    double s = Math.max(0.1, scale);
    s = Math.min(s, Math.min(MAX_IMAGE_SIZE / modelWidth, MAX_IMAGE_SIZE / modelHeight));

    BufferedImage image = new BufferedImage((int)Math.ceil(modelWidth * s), (int)Math.ceil(modelHeight * s), BufferedImage.TYPE_INT_RGB);
    Graphics2D g2 = image.createGraphics();
    try
    {
      Palette palette = Palette.light();
      g2.setColor(palette.background);
      g2.fillRect(0, 0, image.getWidth(), image.getHeight());
      applyHints(g2);
      g2.scale(s, s);
      paintDiagram(g2, palette, null);
    }
    finally
    {
      g2.dispose();
    }
    return image;
  }
}
