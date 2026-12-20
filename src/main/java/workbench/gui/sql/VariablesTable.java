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
package workbench.gui.sql;

import java.awt.event.ActionEvent;
import java.util.List;

import javax.swing.table.TableCellEditor;

import workbench.gui.components.WbTable;

import workbench.sql.VariablePool;

import workbench.util.CollectionUtil;

public abstract class VariablesTable
  extends WbTable
{
  private final DropDownCellEditor dropDownEditor;
  private final String variablePoolID;

  public VariablesTable(String variablePoolID)
  {
    super();
    defaultEditor.addActionListener(this);
    dropDownEditor = new DropDownCellEditor(this);
    dropDownEditor.addActionListener(this);
    this.variablePoolID = variablePoolID;
  }

  @Override
  public void actionPerformed(ActionEvent evt)
  {
    int editRow = getEditingRow();
    stopEditing();
    userStoppedEditing(editRow);
  }

  @Override
  public TableCellEditor getCellEditor(int row, int column)
  {
    if (column == 0)
    {
      return super.getCellEditor(row, column);
    }
    String varName = (String)getValueAt(row, 0);

    List<String> values = VariablePool.getInstance(variablePoolID).getLookupValues(varName);

    if (CollectionUtil.isEmpty(values))
    {
      return super.getCellEditor(row, column);
    }
    dropDownEditor.setValues(values);
    return dropDownEditor;
  }

  public abstract void userStoppedEditing(int row);

}
