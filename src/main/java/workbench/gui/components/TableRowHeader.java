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

import java.awt.*;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

import javax.swing.*;

public class TableRowHeader
  extends JTable
  implements PropertyChangeListener
{
  private final RowHeaderRenderer renderer;
  private final JTable clientTable;

  public TableRowHeader(JTable client)
  {
    super();
    setModel(new TableRowHeaderModel(client));
    clientTable = client;
    renderer = new RowHeaderRenderer(this, client);
    getColumnModel().getColumn(0).setCellRenderer(renderer);
    setSelectionModel(client.getSelectionModel());
    setBackground(client.getBackground());
    setOpaque(false);
    setRowSelectionAllowed(false);
    setAutoscrolls(false);
    setFocusable(false);
    clientTable.addPropertyChangeListener("font", this);
  }

  @Override
  public void setFont(Font f)
  {
    super.setFont(f);
    // the constructor of JTable will eventually call setFont()
    // before the renderer can be assigned.
    if (renderer != null)
    {
      renderer.setFont(f);
    }
  }

  @Override
  public void addNotify()
  {
    super.addNotify();
    setRowHeight(clientTable.getRowHeight());
  }

  /**
   * Adjust the height of the specified row according to the table's
   * height for that row
   */
  public void rowHeightChanged(int row)
  {
    int newHeight = clientTable.getRowHeight(row);
    if (newHeight > 0)
    {
      setRowHeight(row, newHeight);
    }
  }

  /**
   * Adjust the height of all rows according to the clientTable.
   */
  public void rowHeightChanged()
  {
    if (clientTable == null) return;

    int count = clientTable.getRowCount();

    for (int row = 0; row < count; row++)
    {
      setRowHeight(row, clientTable.getRowHeight(row));
    }
  }

  public static void showRowHeader(JTable table)
  {
    Container p = table.getParent();
    if (p instanceof JViewport)
    {
      Container gp = p.getParent();
      if (gp instanceof JScrollPane scrollPane)
      {
        scrollPane.setRowHeaderView(new TableRowHeader(table));
      }
    }
  }

  public static boolean isRowHeaderVisible(JTable table)
  {
    return getRowHeader(table) != null;
  }

  public static TableRowHeader getRowHeader(JTable table)
  {
    Container p = table.getParent();
    if (p instanceof JViewport)
    {
      Container gp = p.getParent();
      if (gp instanceof JScrollPane scrollPane)
      {
        JViewport rowHeaderViewPort = scrollPane.getRowHeader();
        if (rowHeaderViewPort != null)
        {
          Component c = rowHeaderViewPort.getView();
          if (c instanceof TableRowHeader tableRowHeader)
          {
            return tableRowHeader;
          }
        }
      }
    }
    return null;
  }

  public static void removeRowHeader(JTable table)
  {
    Container p = table.getParent();
    if (p instanceof JViewport)
    {
      Container gp = p.getParent();
      if (gp instanceof JScrollPane scrollPane)
      {
        TableRowHeader header = getRowHeader(table);
        if (header != null && header.clientTable != null)
        {
          header.clientTable.getModel().removeTableModelListener(header);
        }
        scrollPane.setRowHeader(null);
      }
    }
  }

  @Override
  public void propertyChange(PropertyChangeEvent evt)
  {
    if (evt.getSource() == clientTable && "font".equals(evt.getPropertyName()))
    {
      Font f = clientTable.getFont();
      setFont(f);
    }
  }
}
