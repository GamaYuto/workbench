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

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.HierarchyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.MatteBorder;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;
import workbench.resource.IconMgr;
import workbench.resource.ResourceMgr;
import workbench.resource.Settings;

import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import workbench.gui.WbSwingUtilities;
import workbench.gui.components.ExtensionFileFilter;
import workbench.gui.components.WbFileChooser;

import workbench.util.CollectionUtil;
import workbench.util.ExceptionUtil;
import workbench.util.StringUtil;
import workbench.util.WbThread;

/**
 * A panel that displays the tables of a schema and their foreign keys as an entity relationship diagram.
 *
 * The diagram is retrieved in a background thread the first time the panel is displayed,
 * and whenever the user requests it. The tables can be arranged automatically, moved with the mouse,
 * the diagram can be zoomed and exported as an image.
 *
 * @see ErdCanvas
 * @see ErdModelBuilder
 */
public class ErdPanel
  extends JPanel
{
  /**
   * The information about what to display is provided by the DbExplorer.
   */
  public interface Source
  {
    WbConnection getConnection();
    String getCatalog();
    String getSchema();

    /**
     * Returns the tables that are currently selected in the list of objects.
     */
    List<TableIdentifier> getSelectedTables();
  }

  public static final String PROP_KEY_ONLY = "workbench.gui.erd.keycolumns.only";
  public static final String PROP_MAX_TABLES = "workbench.gui.erd.max.tables";
  public static final String PROP_LAST_DIR = "workbench.gui.erd.last.dir";
  private static final int DEFAULT_MAX_TABLES = 150;

  /**
   * A diagram for the selected tables is only created if at least this many tables are selected,
   * otherwise the diagram for the whole schema is created.
   */
  private static final int MIN_SELECTION = 2;

  private final Source source;
  private final ErdCanvas canvas;
  private final JScrollPane scroll;
  private final JLabel status;
  private final JLabel zoomLabel;
  private final JButton reloadButton;
  private final JCheckBox keysOnly;

  private ErdModelBuilder currentBuilder;
  private boolean dirty = true;
  private String loadedCatalog;
  private String loadedSchema;

  public ErdPanel(Source source)
  {
    super(new BorderLayout());
    this.source = source;
    this.canvas = new ErdCanvas();
    this.scroll = new JScrollPane(canvas);
    scroll.getVerticalScrollBar().setUnitIncrement(24);
    scroll.getHorizontalScrollBar().setUnitIncrement(24);
    scroll.setBorder(WbSwingUtilities.EMPTY_BORDER);

    reloadButton = createButton(ResourceMgr.getString("LblErdReload"), "refresh", "LblErdReload", () -> load());
    JButton zoomOut = createButton(null, "erd_zoom_out", "LblErdZoomOut", () -> canvas.setZoom(canvas.getZoom() / 1.25));
    JButton zoomIn = createButton(null, "erd_zoom_in", "LblErdZoomIn", () -> canvas.setZoom(canvas.getZoom() * 1.25));
    JButton zoomReset = createButton("100%", null, "LblErdZoomReset", () -> canvas.setZoom(1.0));
    JButton fit = createButton(ResourceMgr.getString("LblErdFit"), "erd_fit", "LblErdFit", () -> fitToWindow());
    JButton arrange = createButton(ResourceMgr.getString("LblErdArrange"), "erd_arrange", "LblErdArrange", () -> canvas.relayout());
    JButton save = createButton(ResourceMgr.getString("LblErdSaveImage"), "erd_image", "LblErdSaveImage", () -> saveAsImage());

    zoomLabel = new JLabel(formatZoom(1.0));
    keysOnly = new JCheckBox(ResourceMgr.getString("LblErdKeysOnly"));
    keysOnly.setToolTipText(ResourceMgr.getDescription("LblErdKeysOnly"));
    keysOnly.setSelected(Settings.getInstance().getBoolProperty(PROP_KEY_ONLY, false));
    canvas.setKeyColumnsOnly(keysOnly.isSelected());
    keysOnly.addActionListener(e ->
    {
      Settings.getInstance().setProperty(PROP_KEY_ONLY, keysOnly.isSelected());
      canvas.setKeyColumnsOnly(keysOnly.isSelected());
    });

    zoomLabel.setHorizontalAlignment(SwingConstants.CENTER);
    zoomLabel.setPreferredSize(new Dimension(zoomLabel.getFontMetrics(zoomLabel.getFont()).stringWidth("1000 %") + 8, zoomLabel.getPreferredSize().height));

    JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEADING, 4, 4));
    Color border = UIManager.getColor("Component.borderColor");
    if (border == null) border = UIManager.getColor("Separator.foreground");
    if (border == null) border = Color.LIGHT_GRAY;
    toolbar.setBorder(new MatteBorder(0, 0, 1, 0, border));
    toolbar.add(reloadButton);
    toolbar.add(createSeparator());
    toolbar.add(zoomOut);
    toolbar.add(zoomLabel);
    toolbar.add(zoomIn);
    toolbar.add(zoomReset);
    toolbar.add(fit);
    toolbar.add(createSeparator());
    toolbar.add(arrange);
    toolbar.add(keysOnly);
    toolbar.add(createSeparator());
    toolbar.add(save);

    status = new JLabel(" ");
    status.setBorder(javax.swing.BorderFactory.createEmptyBorder(2, 6, 2, 6));

    add(toolbar, BorderLayout.NORTH);
    add(scroll, BorderLayout.CENTER);
    add(status, BorderLayout.SOUTH);

    canvas.addPropertyChangeListener(ErdCanvas.PROP_ZOOM, evt -> zoomLabel.setText(formatZoom(canvas.getZoom())));

    // Load the diagram when the panel is displayed for the first time (or if the schema has changed)
    addHierarchyListener(evt ->
    {
      if ((evt.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing())
      {
        if (dirty || schemaChanged())
        {
          load();
        }
      }
    });
  }

  /**
   * Creates a flat button for the toolbar. Either the text or the icon can be null.
   */
  private JButton createButton(String text, String iconName, String tooltipKey, Runnable action)
  {
    JButton button = new JButton(text);
    if (iconName != null)
    {
      button.setIcon(IconMgr.getInstance().getToolbarIcon(iconName));
    }
    button.putClientProperty("JButton.buttonType", "toolBarButton");
    button.setToolTipText(ResourceMgr.getDescription(tooltipKey));
    button.setFocusable(false);
    button.addActionListener(e -> action.run());
    return button;
  }

  private static JSeparator createSeparator()
  {
    JSeparator sep = new JSeparator(SwingConstants.VERTICAL);
    sep.setPreferredSize(new Dimension(6, 20));
    return sep;
  }

  private static String formatZoom(double zoom)
  {
    return Math.round(zoom * 100) + " %";
  }

  public ErdCanvas getCanvas()
  {
    return canvas;
  }

  private boolean schemaChanged()
  {
    return !Objects.equals(loadedCatalog, source.getCatalog()) || !Objects.equals(loadedSchema, source.getSchema());
  }

  /**
   * Discards the current diagram. A new diagram will be created the next time the panel is displayed.
   */
  public void reset()
  {
    cancel();
    dirty = true;
    loadedCatalog = null;
    loadedSchema = null;
    canvas.setModel(null);
    setStatus(" ", false);
  }

  /**
   * Called when another catalog or schema was selected in the DbExplorer.
   * The diagram is discarded and, if it is currently visible, created again.
   */
  public void onSchemaSelected()
  {
    WbSwingUtilities.invoke(() ->
    {
      reset();
      if (isShowing()) load();
    });
  }

  public void cancel()
  {
    ErdModelBuilder builder = currentBuilder;
    currentBuilder = null;
    if (builder != null) builder.cancel();
  }

  private void setStatus(String text, boolean error)
  {
    status.setText(StringUtil.isBlank(text) ? " " : text);
    Color errorColor = UIManager.getColor("Component.error.focusedBorderColor");
    if (errorColor == null) errorColor = Color.RED;
    status.setForeground(error ? errorColor : UIManager.getColor("Label.foreground"));
  }

  private void fitToWindow()
  {
    Dimension size = scroll.getViewport().getExtentSize();
    canvas.setZoom(canvas.calculateFitZoom(size));
  }

  /**
   * Retrieves the tables and foreign keys in a background thread and displays them.
   *
   * If two or more tables are selected in the object list, only those tables (and the tables they reference) are displayed.
   * Otherwise all tables of the current schema are displayed, but not more than the number defined by
   * the property {@link #PROP_MAX_TABLES}.
   */
  public void load()
  {
    final WbConnection con = source.getConnection();
    if (con == null)
    {
      setStatus(ResourceMgr.getString("MsgErdNoConnection"), false);
      return;
    }

    cancel();
    final String catalog = source.getCatalog();
    final String schema = source.getSchema();
    final List<TableIdentifier> selected = source.getSelectedTables();
    final int maxTables = Settings.getInstance().getIntProperty(PROP_MAX_TABLES, DEFAULT_MAX_TABLES);

    final ErdModelBuilder builder = new ErdModelBuilder(con);
    currentBuilder = builder;
    dirty = false;
    loadedCatalog = catalog;
    loadedSchema = schema;
    reloadButton.setEnabled(false);
    setStatus(ResourceMgr.getString("MsgErdLoading"), false);
    WbSwingUtilities.showWaitCursor(this);

    WbThread.startVirtualThread("ER diagram", () ->
    {
      try
      {
        List<TableIdentifier> tables;
        int total;
        if (selected != null && selected.size() >= MIN_SELECTION)
        {
          tables = selected;
          total = selected.size();
        }
        else
        {
          tables = ErdModelBuilder.retrieveTables(con, catalog, schema);
          total = tables.size();
        }

        boolean truncated = maxTables > 0 && tables.size() > maxTables;
        if (truncated)
        {
          tables = tables.subList(0, maxTables);
        }

        final ErdModel model = builder.build(tables);
        final int shown = tables.size();
        final boolean wasTruncated = truncated;
        final int allTables = total;
        WbSwingUtilities.invoke(() ->
        {
          if (builder != currentBuilder || model == null) return;
          displayModel(model);
          String msg = ResourceMgr.getString("MsgErdSummary");
          msg = StringUtil.replace(msg, "%tables%", Integer.toString(model.getTables().size()));
          msg = StringUtil.replace(msg, "%relations%", Integer.toString(model.getRelations().size()));
          if (wasTruncated)
          {
            String warn = ResourceMgr.getString("MsgErdTruncated");
            warn = StringUtil.replace(warn, "%shown%", Integer.toString(shown));
            warn = StringUtil.replace(warn, "%total%", Integer.toString(allTables));
            msg = msg + "  -  " + warn;
          }
          if (model.isEmpty()) msg = ResourceMgr.getString("MsgErdNoTables");
          setStatus(msg, false);
        });
      }
      catch (Throwable th)
      {
        LogMgr.logError(new CallerInfo(){}, "Could not retrieve the data for the ER diagram", th);
        final String msg = StringUtil.replace(ResourceMgr.getString("ErrErdLoad"), "%error%", ExceptionUtil.getDisplay(th));
        WbSwingUtilities.invoke(() ->
        {
          if (builder == currentBuilder) setStatus(msg, true);
        });
      }
      finally
      {
        WbSwingUtilities.invoke(() ->
        {
          if (builder == currentBuilder)
          {
            reloadButton.setEnabled(true);
            WbSwingUtilities.showDefaultCursor(ErdPanel.this);
          }
        });
      }
    });
  }

  private void displayModel(ErdModel model)
  {
    canvas.setModel(model);
    canvas.setZoom(1.0);
    SwingUtilities.invokeLater(() ->
    {
      // a large diagram is reduced so that it is more likely to be visible completely
      Dimension size = scroll.getViewport().getExtentSize();
      double fitZoom = canvas.calculateFitZoom(size);
      canvas.setZoom(Math.max(0.35, fitZoom));
      scroll.getViewport().setViewPosition(new java.awt.Point(0, 0));
    });
  }

  /**
   * Asks the user for a file name and saves the diagram as an image (PNG or JPEG).
   */
  public void saveAsImage()
  {
    if (canvas.getModel().isEmpty()) return;

    String last = Settings.getInstance().getProperty(PROP_LAST_DIR, Settings.getInstance().getLastExportDir());
    File dir = StringUtil.isBlank(last) ? null : new File(last);

    JFileChooser fc = dir == null ? new WbFileChooser() : new WbFileChooser(dir);
    ExtensionFileFilter png = new ExtensionFileFilter(ResourceMgr.getString("TxtErdFilterPng"), CollectionUtil.arrayList("png"), true);
    ExtensionFileFilter jpg = new ExtensionFileFilter(ResourceMgr.getString("TxtErdFilterJpg"), CollectionUtil.arrayList("jpg", "jpeg"), true);
    fc.setAcceptAllFileFilterUsed(false);
    fc.addChoosableFileFilter(png);
    fc.addChoosableFileFilter(jpg);
    fc.setFileFilter(png);
    fc.setSelectedFile(new File(dir == null ? new File(".") : dir, createDefaultFilename()));

    if (fc.showSaveDialog(SwingUtilities.getWindowAncestor(this)) != JFileChooser.APPROVE_OPTION) return;

    File file = fc.getSelectedFile();
    if (!hasImageExtension(file))
    {
      String ext = fc.getFileFilter() == jpg ? ".jpg" : ".png";
      file = new File(file.getParentFile(), file.getName() + ext);
    }

    if (file.exists())
    {
      String msg = ResourceMgr.getFormattedString("ErrDownloadFileExists", file.getName());
      if (!WbSwingUtilities.getYesNo(this, msg)) return;
    }

    try
    {
      // twice the size, so that the image is sharp on high resolution displays
      BufferedImage image = canvas.renderToImage(2.0);
      writeImage(image, file);
      Settings.getInstance().setProperty(PROP_LAST_DIR, file.getParentFile().getAbsolutePath());
    }
    catch (Exception ex)
    {
      LogMgr.logError(new CallerInfo(){}, "Could not save the ER diagram to " + file, ex);
      String msg = StringUtil.replace(ResourceMgr.getString("ErrErdSaveImage"), "%error%", ExceptionUtil.getDisplay(ex));
      WbSwingUtilities.showErrorMessage(this, msg);
    }
  }

  private String createDefaultFilename()
  {
    String name = loadedSchema;
    if (StringUtil.isBlank(name)) name = loadedCatalog;
    if (StringUtil.isBlank(name)) name = "er-diagram";
    return name.replaceAll("[^A-Za-z0-9_.-]", "_") + ".png";
  }

  private static boolean hasImageExtension(File file)
  {
    String name = file.getName().toLowerCase(Locale.ROOT);
    return name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg");
  }

  /**
   * Writes the image as JPEG if the file has a .jpg or .jpeg extension, otherwise as PNG.
   *
   * @throws IOException if the image could not be written
   */
  public static void writeImage(BufferedImage image, File file)
    throws IOException
  {
    String name = file.getName().toLowerCase(Locale.ROOT);
    String format = (name.endsWith(".jpg") || name.endsWith(".jpeg")) ? "jpg" : "png";
    if (image == null || !ImageIO.write(image, format, file))
    {
      throw new IOException("Could not write image " + file.getAbsolutePath());
    }
  }
}
