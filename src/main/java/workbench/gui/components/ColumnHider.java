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

import java.util.ArrayList;
import java.util.List;

import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;

public class ColumnHider
{
  private final List<TableColumn> hiddenColumns;
  private final TableColumnModel columnModel;

  public ColumnHider(TableColumnModel model)
  {
    columnModel = model;
    hiddenColumns = new ArrayList<>(model.getColumnCount());
  }

  public void hideColumn(Object identifier)
  {
    if (isHidden(identifier)) return;

    int index = columnModel.getColumnIndex(identifier);
    if (index > -1)
    {
      TableColumn col = columnModel.getColumn(index);
      this.hiddenColumns.add(col);
      this.columnModel.removeColumn(col);
    }
  }

  public void showColumn(Object identifier)
  {
    TableColumn col = getHiddenColumn(identifier);
    if (col != null)
    {
      columnModel.addColumn(col);
    }
  }

  private boolean isHidden(Object identifier)
  {
    return getHiddenColumn(identifier) != null;
  }

  private TableColumn getHiddenColumn(Object identifier)
  {
    if (identifier == null) return null;
    for (TableColumn col : hiddenColumns)
    {
      Object id = col.getIdentifier();
      if (id != null)
      {
        if (col.getIdentifier().equals(identifier)) return col;
      }
    }
    return null;
  }

}
