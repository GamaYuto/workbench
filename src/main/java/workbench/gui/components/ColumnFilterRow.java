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
package workbench.gui.components;

import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.ChangeEvent;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.TableColumnModelEvent;
import javax.swing.event.TableColumnModelListener;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;

import workbench.resource.ResourceMgr;

import workbench.storage.DataStore;
import workbench.storage.filter.AndExpression;
import workbench.storage.filter.ContainsComparator;
import workbench.storage.filter.FilterExpression;

import workbench.util.StringUtil;

/**
 * A row with one text box for each column of a {@link WbTable}, displayed directly below the column headers.
 *
 * Whatever is typed into a box is used to filter the rows that are already loaded.
 * A row is displayed if the value of each column that has a text contains that text (ignoring the case).
 * <p>
 * If a {@link ServerSearch} is defined, the rows are searched in the database first, so that rows are found
 * that are not part of the rows that are currently displayed. The texts stay in the boxes while the data is retrieved again.
 * </p>
 * The boxes are always as wide as their column and follow the column when it is resized or moved.
 *
 * @see WbTable#setColumnFilterVisible(boolean)
 */
public class ColumnFilterRow
  extends JPanel
  implements TableColumnModelListener, PropertyChangeListener
{
  private static final int APPLY_DELAY = 300;
  private static final int SERVER_APPLY_DELAY = 600;

  /**
   * Searches the rows in the database instead of only in the rows that are already loaded.
   */
  public interface ServerSearch
  {
    enum Result
    {
      /** The rows that are displayed are the ones to be filtered: nothing was started */
      NOT_NEEDED,
      /** The data is retrieved again, the filter is applied to the new rows when they are displayed */
      STARTED,
      /** The connection is busy, the search needs to be repeated later */
      BUSY
    }

    /**
     * @param columnNames  the names of the columns
     * @param texts        the text for each column (same order as the columns), may be blank
     */
    Result search(List<String> columnNames, List<String> texts);
  }

  private final WbTable table;
  private final Map<TableColumn, JTextField> fields = new HashMap<>();
  private final Timer applyTimer;
  private final DocumentListener documentListener;
  private TableColumnModel observedModel;
  private boolean rebuildPending;
  private boolean applying;
  private boolean clearing;
  private ServerSearch serverSearch;
  private Map<String, String> textsToRestore;
  private String columnWithFocus;

  public ColumnFilterRow(WbTable client)
  {
    super(null);
    this.table = client;
    this.applyTimer = new Timer(APPLY_DELAY, (ActionEvent e) -> applyFilter());
    this.applyTimer.setRepeats(false);
    this.documentListener = new DocumentListener()
    {
      @Override
      public void insertUpdate(DocumentEvent e)
      {
        textChanged();
      }

      @Override
      public void removeUpdate(DocumentEvent e)
      {
        textChanged();
      }

      @Override
      public void changedUpdate(DocumentEvent e)
      {
        textChanged();
      }
    };

    this.observedModel = table.getColumnModel();
    this.observedModel.addColumnModelListener(this);
    this.table.addPropertyChangeListener("model", this);
    this.table.addPropertyChangeListener("columnModel", this);
    rebuildFields();
  }

  /**
   * Remove all listeners. The row cannot be used after this.
   */
  public void dispose()
  {
    applyTimer.stop();
    if (observedModel != null)
    {
      observedModel.removeColumnModelListener(this);
      observedModel = null;
    }
    table.removePropertyChangeListener("model", this);
    table.removePropertyChangeListener("columnModel", this);
    clearFields();
  }

  /**
   * Create the filter that selects the rows containing the text that was entered for the columns.
   *
   * @param columnNames  the names of the columns
   * @param texts        the text for each column (same order as the columns). Blank texts are ignored.
   *
   * @return the filter or null if no text was entered.
   */
  public static FilterExpression createFilter(List<String> columnNames, List<String> texts)
  {
    AndExpression result = null;
    int count = Math.min(columnNames.size(), texts.size());
    for (int i=0; i < count; i++)
    {
      String text = StringUtil.trimToNull(texts.get(i));
      String column = columnNames.get(i);
      if (text == null || column == null) continue;

      if (result == null)
      {
        result = new AndExpression();
      }
      result.addColumnExpression(column, new ContainsComparator(), text, true);
    }
    return result;
  }

  public void setServerSearch(ServerSearch search)
  {
    this.serverSearch = search;
    this.applyTimer.setInitialDelay(search == null ? APPLY_DELAY : SERVER_APPLY_DELAY);
    String tip = getTip();
    for (JTextField field : fields.values())
    {
      field.setToolTipText(tip);
    }
  }

  private String getTip()
  {
    return ResourceMgr.getString(serverSearch == null ? "TxtColumnFilterTip" : "TxtColumnFilterTipDb");
  }

  /**
   * Returns true while the data is retrieved again because of a search in the database.
   *
   * During that time the texts must not be removed.
   */
  public boolean isWaitingForData()
  {
    return textsToRestore != null;
  }

  /**
   * Returns true while this row applies its own filter to the table.
   *
   * This is used by the table to detect filters that were defined elsewhere.
   */
  public boolean isApplyingFilter()
  {
    return applying;
  }

  /**
   * Remove the text from all boxes without changing the filter of the table.
   *
   * This is called if the filter of the table was reset or replaced from the outside.
   */
  public void clearTexts()
  {
    applyTimer.stop();
    clearing = true;
    try
    {
      for (JTextField field : fields.values())
      {
        if (field.getText().length() > 0)
        {
          field.setText("");
        }
      }
    }
    finally
    {
      clearing = false;
    }
  }

  /**
   * Put the cursor into the box of the first column.
   */
  public void focusFirstField()
  {
    TableColumnModel cm = table.getColumnModel();
    if (cm.getColumnCount() == 0) return;
    final JTextField field = fields.get(cm.getColumn(0));
    if (field != null)
    {
      // the row must be displayed before it can get the focus
      SwingUtilities.invokeLater(field::requestFocusInWindow);
    }
  }

  private void textChanged()
  {
    if (clearing) return;
    textsToRestore = null;
    applyTimer.restart();
  }

  private void applyFilter()
  {
    DataStore ds = table.getDataStore();
    if (ds == null) return;

    TableColumnModel cm = table.getColumnModel();
    int count = cm.getColumnCount();
    List<String> names = new ArrayList<>(count);
    List<String> texts = new ArrayList<>(count);
    for (int i=0; i < count; i++)
    {
      TableColumn col = cm.getColumn(i);
      JTextField field = fields.get(col);
      int modelIndex = col.getModelIndex();
      if (field == null || modelIndex < 0 || modelIndex >= ds.getColumnCount()) continue;
      names.add(ds.getColumnName(modelIndex));
      texts.add(field.getText());
    }

    if (serverSearch != null)
    {
      ServerSearch.Result result = serverSearch.search(names, texts);
      if (result == ServerSearch.Result.BUSY)
      {
        applyTimer.restart();
        return;
      }
      if (result == ServerSearch.Result.STARTED)
      {
        // the boxes are re-created when the new data arrives
        textsToRestore = new HashMap<>();
        columnWithFocus = null;
        for (int i=0; i < names.size(); i++)
        {
          textsToRestore.put(names.get(i).toLowerCase(), texts.get(i));
        }
        for (Map.Entry<TableColumn, JTextField> entry : fields.entrySet())
        {
          int modelIndex = entry.getKey().getModelIndex();
          if (entry.getValue().isFocusOwner() && modelIndex > -1 && modelIndex < ds.getColumnCount())
          {
            columnWithFocus = ds.getColumnName(modelIndex);
          }
        }
        return;
      }
    }
    applyClientFilter(names, texts);
  }

  private void applyClientFilter(List<String> names, List<String> texts)
  {
    FilterExpression filter = createFilter(names, texts);

    applying = true;
    try
    {
      if (filter == null)
      {
        table.resetFilter(false);
      }
      else
      {
        // do not adjust the column widths, otherwise the boxes would jump around while typing
        table.applyFilter(filter, false);
      }
    }
    finally
    {
      applying = false;
    }
  }

  /**
   * Put the texts that were entered before the data was retrieved again into the new boxes
   * and filter the new rows with them.
   *
   * @return true if the texts were restored
   */
  private boolean restoreTexts()
  {
    DataStore ds = table.getDataStore();
    TableColumnModel cm = table.getColumnModel();
    if (textsToRestore == null || ds == null || cm.getColumnCount() == 0) return false;

    Map<String, String> saved = textsToRestore;
    textsToRestore = null;

    List<String> names = new ArrayList<>();
    List<String> texts = new ArrayList<>();
    List<JTextField> boxes = new ArrayList<>();
    JTextField toFocus = null;
    for (int i=0; i < cm.getColumnCount(); i++)
    {
      TableColumn col = cm.getColumn(i);
      JTextField field = fields.get(col);
      int modelIndex = col.getModelIndex();
      if (field == null || modelIndex < 0 || modelIndex >= ds.getColumnCount()) continue;
      String name = ds.getColumnName(modelIndex);
      String text = saved.get(name.toLowerCase());

      // a result with different columns is not the one that was searched
      if (text == null) return false;
      boxes.add(field);
      names.add(name);
      texts.add(text);
      if (name.equalsIgnoreCase(columnWithFocus))
      {
        toFocus = field;
      }
    }

    clearing = true;
    try
    {
      for (int i=0; i < boxes.size(); i++)
      {
        boxes.get(i).setText(texts.get(i));
      }
    }
    finally
    {
      clearing = false;
    }
    applyClientFilter(names, texts);

    // the box that was used to type the text was removed together with the old data
    if (toFocus != null)
    {
      final JTextField box = toFocus;
      columnWithFocus = null;
      SwingUtilities.invokeLater(() ->
      {
        box.requestFocusInWindow();
        box.setCaretPosition(box.getText().length());
      });
    }
    return true;
  }

  private void clearFields()
  {
    for (JTextField field : fields.values())
    {
      field.getDocument().removeDocumentListener(documentListener);
    }
    fields.clear();
    removeAll();
  }

  private void rebuildFields()
  {
    rebuildPending = false;
    applyTimer.stop();
    clearFields();

    TableColumnModel cm = table.getColumnModel();
    String tip = getTip();
    int count = cm.getColumnCount();
    for (int i=0; i < count; i++)
    {
      final TableColumn col = cm.getColumn(i);
      final JTextField field = new JTextField();
      field.setToolTipText(tip);
      field.getDocument().addDocumentListener(documentListener);
      field.addKeyListener(new KeyAdapter()
      {
        @Override
        public void keyPressed(KeyEvent e)
        {
          if (e.getKeyCode() == KeyEvent.VK_ESCAPE)
          {
            e.consume();
            field.setText("");
          }
          else if (e.getKeyCode() == KeyEvent.VK_ENTER)
          {
            e.consume();
            applyTimer.stop();
            applyFilter();
          }
        }
      });
      fields.put(col, field);
      add(field);
    }
    restoreTexts();
    revalidate();
    repaint();
  }

  /**
   * The columns of the table are removed and added one by one when a new result is displayed,
   * so the boxes are only re-created once after all events have been processed.
   */
  private void scheduleRebuild()
  {
    if (rebuildPending) return;
    rebuildPending = true;
    SwingUtilities.invokeLater(() ->
    {
      if (rebuildPending && observedModel != null)
      {
        rebuildFields();
      }
    });
  }

  private int getFieldHeight()
  {
    for (JTextField field : fields.values())
    {
      return field.getPreferredSize().height;
    }
    return new JTextField().getPreferredSize().height;
  }

  @Override
  public Dimension getPreferredSize()
  {
    return new Dimension(table.getColumnModel().getTotalColumnWidth(), getFieldHeight());
  }

  @Override
  public Dimension getMinimumSize()
  {
    return new Dimension(0, getFieldHeight());
  }

  @Override
  public void doLayout()
  {
    TableColumnModel cm = table.getColumnModel();
    int count = cm.getColumnCount();
    int height = getHeight();
    int x = 0;
    for (int i=0; i < count; i++)
    {
      TableColumn col = cm.getColumn(i);
      int width = col.getWidth();
      JTextField field = fields.get(col);
      if (field != null)
      {
        field.setBounds(x, 0, width, height);
      }
      x += width;
    }
  }

  @Override
  public void columnAdded(TableColumnModelEvent e)
  {
    scheduleRebuild();
  }

  @Override
  public void columnRemoved(TableColumnModelEvent e)
  {
    scheduleRebuild();
  }

  @Override
  public void columnMoved(TableColumnModelEvent e)
  {
    revalidate();
    repaint();
  }

  @Override
  public void columnMarginChanged(ChangeEvent e)
  {
    revalidate();
    repaint();
  }

  @Override
  public void columnSelectionChanged(ListSelectionEvent e)
  {
  }

  @Override
  public void propertyChange(PropertyChangeEvent evt)
  {
    if ("columnModel".equals(evt.getPropertyName()))
    {
      if (observedModel != null)
      {
        observedModel.removeColumnModelListener(this);
      }
      observedModel = table.getColumnModel();
      observedModel.addColumnModelListener(this);
    }
    // a new data model (or column model) means a new result: the old texts do not apply anymore
    scheduleRebuild();
  }
}
