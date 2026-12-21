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

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
  private static final double CELL_PADDING_X = 10;
  private static final double HEADER_PADDING_Y = 7;
  private static final double ROW_PADDING_Y = 3;
  private static final double MIN_TABLE_WIDTH = 160;
  private static final double MAX_TABLE_WIDTH = 420;
  private static final double COLUMN_GAP = 18;
  private static final double CORNER_RADIUS = 10;
  private static final double BADGE_WIDTH = 22;
  private static final double BADGE_GAP = 8;
  private static final double HEADER_ICON_WIDTH = 13;
  private static final double HEADER_ICON_GAP = 7;
  private static final double GRID_SIZE = 24;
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
  private Font badgeFont;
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

    // the tab font of the modern look is a semibold font, otherwise fall back to a bold font
    Font semibold = UIManager.getFont("TabbedPane.font");
    if (semibold != null && semibold.getName().toLowerCase().contains("semibold"))
    {
      headerFont = semibold.deriveFont(base.getSize2D());
    }
    else
    {
      headerFont = base.deriveFont(Font.BOLD);
    }
    typeFont = base.deriveFont(Font.PLAIN, Math.max(8f, base.getSize2D() - 1f));
    badgeFont = base.deriveFont(Font.BOLD, Math.max(7f, base.getSize2D() - 3f));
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

      rowHeight = nameMetrics.getHeight() + 2 * ROW_PADDING_Y;
      headerHeight = headerMetrics.getHeight() + 2 * HEADER_PADDING_Y;

      for (ErdTable table : model.getTables())
      {
        double width = headerMetrics.stringWidth(table.getName()) + HEADER_ICON_WIDTH + HEADER_ICON_GAP + 2 * CELL_PADDING_X;
        List<ErdColumn> columns = getVisibleColumns(table);
        double markerWidth = getMarkerWidth(columns);
        for (ErdColumn col : columns)
        {
          double w = markerWidth + nameMetrics.stringWidth(col.getName()) + COLUMN_GAP + typeMetrics.stringWidth(shortType(col.getType())) + 2 * CELL_PADDING_X;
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

  /**
   * The space that is reserved in front of the column names for the PK/FK labels.
   * Tables without key columns do not need it.
   */
  private static double getMarkerWidth(List<ErdColumn> columns)
  {
    for (ErdColumn col : columns)
    {
      if (col.isKeyColumn()) return BADGE_WIDTH + BADGE_GAP;
    }
    return 0;
  }

  /**
   * Shortens the type names that the databases report, e.g. "CHARACTER VARYING(60)" becomes "varchar(60)".
   */
  static String shortType(String type)
  {
    if (type == null) return "";
    String t = type.trim().toLowerCase();
    t = t.replace("national character varying", "nvarchar");
    t = t.replace("character varying", "varchar");
    t = t.replace("national character", "nchar");
    t = t.replace("character", "char");
    t = t.replace("double precision", "double");
    t = t.replace("timestamp without time zone", "timestamp");
    t = t.replace("timestamp with time zone", "timestamptz");
    t = t.replace("time without time zone", "time");
    t = t.replace("time with time zone", "timetz");
    t = t.replace("integer", "int");
    return t;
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
    Color grid;
    Color card;
    Color cardBorder;
    Color header;
    Color headerText;
    Color headerIcon;
    Color externalHeader;
    Color externalText;
    Color divider;
    Color text;
    Color mutedText;
    Color line;
    Color accent;
    Color pkBackground;
    Color pkText;
    Color fkBackground;
    Color fkText;
    Color shadow;

    static Palette light()
    {
      Palette p = new Palette();
      p.background = new Color(0xF6F7F9);
      p.grid = new Color(0xDDE1E7);
      p.card = Color.WHITE;
      p.cardBorder = new Color(0xD3D9E1);
      p.header = new Color(0xEAF1FB);
      p.headerText = new Color(0x1F2937);
      p.headerIcon = new Color(0x2F7BD6);
      p.externalHeader = new Color(0xF0F1F4);
      p.externalText = new Color(0x4B5563);
      p.divider = new Color(0xDDE3EB);
      p.text = new Color(0x1F2937);
      p.mutedText = new Color(0x6B7280);
      p.line = new Color(0x8793A6);
      p.accent = new Color(0x2F7BD6);
      p.pkBackground = new Color(0xFCEFC7);
      p.pkText = new Color(0x8A5A00);
      p.fkBackground = new Color(0xDCEAFB);
      p.fkText = new Color(0x1F5FBF);
      p.shadow = new Color(0x0F172A);
      return p;
    }

    static Palette dark()
    {
      Palette p = new Palette();
      p.background = new Color(0x1E1F22);
      p.grid = new Color(0x2C2E33);
      p.card = new Color(0x2B2D30);
      p.cardBorder = new Color(0x44474D);
      p.header = new Color(0x33425A);
      p.headerText = new Color(0xE6EAF0);
      p.headerIcon = new Color(0x6AA5E8);
      p.externalHeader = new Color(0x34363B);
      p.externalText = new Color(0xAEB5BF);
      p.divider = new Color(0x3C3F45);
      p.text = new Color(0xDFE1E5);
      p.mutedText = new Color(0x8B949E);
      p.line = new Color(0x7C8797);
      p.accent = new Color(0x5C9DEB);
      p.pkBackground = new Color(0x4A3C14);
      p.pkText = new Color(0xE9C46A);
      p.fkBackground = new Color(0x1F3A5F);
      p.fkText = new Color(0x7FB2F0);
      p.shadow = Color.BLACK;
      return p;
    }
  }

  private Palette currentPalette()
  {
    Color bg = getBackground();
    if (bg == null) bg = UIManager.getColor("Panel.background");
    if (bg == null) return Palette.light();
    double luminance = 0.2126 * bg.getRed() + 0.7152 * bg.getGreen() + 0.0722 * bg.getBlue();
    return luminance < 110 ? Palette.dark() : Palette.light();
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
      Rectangle visible = g2.getClipBounds();
      g2.scale(zoom, zoom);
      paintGrid(g2, palette, visible);
      paintDiagram(g2, palette, hoverTable == null ? dragTable : hoverTable);
    }
    finally
    {
      g2.dispose();
    }
  }

  /**
   * Draws the dots in the background (only in the area that is visible).
   */
  private void paintGrid(Graphics2D g2, Palette palette, Rectangle visible)
  {
    if (zoom < 0.35) return;
    if (visible == null) visible = new Rectangle(0, 0, getWidth(), getHeight());

    double startX = Math.floor(visible.x / zoom / GRID_SIZE) * GRID_SIZE;
    double startY = Math.floor(visible.y / zoom / GRID_SIZE) * GRID_SIZE;
    double endX = (visible.x + visible.width) / zoom;
    double endY = (visible.y + visible.height) / zoom;

    g2.setColor(palette.grid);
    Rectangle2D.Double dot = new Rectangle2D.Double();
    for (double y = startY; y <= endY; y += GRID_SIZE)
    {
      for (double x = startX; x <= endX; x += GRID_SIZE)
      {
        dot.setRect(x - 0.75, y - 0.75, 1.5, 1.5);
        g2.fill(dot);
      }
    }
  }

  private void paintDiagram(Graphics2D g2, Palette palette, ErdTable highlighted)
  {
    initFonts();
    if (rowHeight == 0) measureTables();

    // when a table is highlighted, the tables that are connected to it stay visible and everything else is dimmed
    Set<ErdTable> related = new HashSet<>();
    if (highlighted != null)
    {
      related.add(highlighted);
      for (ErdRelation rel : model.getRelations())
      {
        if (rel.getChild() == highlighted) related.add(rel.getParent());
        else if (rel.getParent() == highlighted) related.add(rel.getChild());
      }
    }

    Map<ErdRelation, List<Point2D>> allRoutes = getRoutes();

    // the lines of the highlighted table are drawn last, so that they are on top of the others
    for (int pass = 0; pass < 2; pass++)
    {
      for (ErdRelation rel : model.getRelations())
      {
        boolean emphasize = highlighted != null && (rel.getChild() == highlighted || rel.getParent() == highlighted);
        if (emphasize != (pass == 1)) continue;
        boolean dimmed = highlighted != null && !emphasize;
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, dimmed ? 0.3f : 1f));
        g2.setColor(emphasize ? palette.accent : palette.line);
        g2.setStroke(new BasicStroke(emphasize ? 2f : 1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        drawRelation(g2, allRoutes.get(rel));
      }
    }

    for (ErdTable table : model.getTables())
    {
      boolean dimmed = highlighted != null && !related.contains(table);
      g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, dimmed ? 0.45f : 1f));
      drawTable(g2, palette, table, table == highlighted);
    }
    g2.setComposite(AlphaComposite.SrcOver);
  }

  private void drawRelation(Graphics2D g2, List<Point2D> points)
  {
    if (points == null || points.size() < 2) return;

    // a line with rounded corners
    Path2D.Double path = new Path2D.Double();
    Point2D first = points.get(0);
    path.moveTo(first.getX(), first.getY());
    for (int i=1; i < points.size() - 1; i++)
    {
      Point2D before = points.get(i - 1);
      Point2D corner = points.get(i);
      Point2D after = points.get(i + 1);
      double radius = Math.min(8, Math.min(before.distance(corner), corner.distance(after)) / 2);
      double[] in = direction(before, corner);
      double[] out = direction(corner, after);
      path.lineTo(corner.getX() - in[0] * radius, corner.getY() - in[1] * radius);
      path.quadTo(corner.getX(), corner.getY(), corner.getX() + out[0] * radius, corner.getY() + out[1] * radius);
    }
    Point2D last = points.get(points.size() - 1);
    path.lineTo(last.getX(), last.getY());
    g2.draw(path);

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

    RoundRectangle2D outline = new RoundRectangle2D.Double(x, y, w, h, CORNER_RADIUS, CORNER_RADIUS);

    // soft shadow
    for (int i=1; i <= 3; i++)
    {
      int alpha = Math.max(4, (highlighted ? 30 : 18) - (i - 1) * 6);
      g2.setColor(new Color(palette.shadow.getRed(), palette.shadow.getGreen(), palette.shadow.getBlue(), alpha));
      g2.fill(new RoundRectangle2D.Double(x - i + 1, y + i, w + 2 * i - 2, h + 1, CORNER_RADIUS + i, CORNER_RADIUS + i));
    }

    g2.setColor(palette.card);
    g2.fill(outline);

    boolean external = table.isExternal();
    Shape oldClip = g2.getClip();
    g2.clip(outline);
    g2.setColor(external ? palette.externalHeader : palette.header);
    g2.fill(new Rectangle2D.Double(x, y, w, headerHeight));
    g2.setClip(oldClip);

    List<ErdColumn> columns = getVisibleColumns(table);
    if (!columns.isEmpty())
    {
      g2.setColor(palette.divider);
      g2.setStroke(new BasicStroke(1f));
      g2.draw(new Line2D.Double(x, y + headerHeight, x + w, y + headerHeight));
    }

    // header: icon and name of the table
    drawTableIcon(g2, x + CELL_PADDING_X, y + (headerHeight - 11) / 2, external ? palette.externalText : palette.headerIcon);
    g2.setFont(headerFont);
    FontMetrics hm = g2.getFontMetrics();
    g2.setColor(external ? palette.externalText : palette.headerText);
    double headerTextX = x + CELL_PADDING_X + HEADER_ICON_WIDTH + HEADER_ICON_GAP;
    g2.drawString(fit(table.getName(), hm, x + w - CELL_PADDING_X - headerTextX), (float)headerTextX, (float)(y + HEADER_PADDING_Y + hm.getAscent()));

    g2.setFont(nameFont);
    FontMetrics nm = g2.getFontMetrics();
    FontMetrics tm = g2.getFontMetrics(typeFont);
    double markerWidth = getMarkerWidth(columns);

    double rowY = y + headerHeight;
    for (ErdColumn col : columns)
    {
      double baseline = rowY + (rowHeight - nm.getHeight()) / 2 + nm.getAscent();

      if (col.isPrimaryKey() || col.isForeignKey())
      {
        drawKeyBadge(g2, palette, col.isPrimaryKey(), x + CELL_PADDING_X, rowY + rowHeight / 2);
      }

      String columnType = shortType(col.getType());
      double typeWidth = tm.stringWidth(columnType);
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
        String type = fit(columnType, tm, typeSpace);
        g2.drawString(type, (float)(x + w - CELL_PADDING_X - tm.stringWidth(type)), (float)baseline);
      }
      rowY += rowHeight;
    }

    g2.setColor(highlighted ? palette.accent : palette.cardBorder);
    g2.setStroke(new BasicStroke(highlighted ? 1.8f : 1f));
    g2.draw(outline);
  }

  /**
   * Draws the small "PK" or "FK" label in front of a column.
   */
  private void drawKeyBadge(Graphics2D g2, Palette palette, boolean primaryKey, double x, double centerY)
  {
    FontMetrics bm = g2.getFontMetrics(badgeFont);
    double height = bm.getHeight() + 2;
    double top = centerY - height / 2;
    g2.setColor(primaryKey ? palette.pkBackground : palette.fkBackground);
    g2.fill(new RoundRectangle2D.Double(x, top, BADGE_WIDTH, height, 6, 6));

    String label = primaryKey ? "PK" : "FK";
    g2.setFont(badgeFont);
    g2.setColor(primaryKey ? palette.pkText : palette.fkText);
    g2.drawString(label, (float)(x + (BADGE_WIDTH - bm.stringWidth(label)) / 2), (float)(top + 1 + bm.getAscent()));
  }

  /**
   * Draws a very small table (frame, header line and one column line) in front of the table name.
   */
  private void drawTableIcon(Graphics2D g2, double x, double y, Color color)
  {
    double h = 11;
    g2.setColor(color);
    g2.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    g2.draw(new RoundRectangle2D.Double(x, y, HEADER_ICON_WIDTH, h, 3, 3));
    g2.draw(new Line2D.Double(x, y + 3.6, x + HEADER_ICON_WIDTH, y + 3.6));
    g2.draw(new Line2D.Double(x + HEADER_ICON_WIDTH / 2, y + 3.6, x + HEADER_ICON_WIDTH / 2, y + h));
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
      g2.setColor(Color.WHITE);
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
