/*
 * This file is part of SQL Workbench/J, https://www.sql-workbench.eu
 *
 * Copyright 2002-2026 Thomas Kellerer.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * You may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */
package workbench.gui.sql;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JComponent;
import javax.swing.text.JTextComponent;

import workbench.interfaces.NullableEditor;
import workbench.interfaces.ResultSetter;

import workbench.gui.components.WbTable;

import workbench.util.WbDateFormatter;

public class ForeignKeySetter
  implements ResultSetter
{
  private final WbTable table;

  public ForeignKeySetter(WbTable table)
  {
    this.table = table;
  }

  @Override
  public Map<String, Object> getFKValues(List<String> columns)
  {
    Map<String, Object> result = new HashMap<>(columns.size());
    int tableRow = table.getEditingRow();
    if (tableRow < 0) return result;

    for (String name : columns)
    {
      int colIndex = table.getColumnIndex(name);
      if (colIndex > -1)
      {
        result.put(name, table.getValueAt(tableRow, colIndex));
      }
    }
    return result;
  }

  @Override
  public void setResult(final List<Map<String, Object>> valueList, Map<String, String> fkColumnMap)
  {
    int row = table.getEditingRow();
    int editColumnIndex = table.getEditingColumn();
    if (editColumnIndex < 0 || row < 0) return;

    String editColumn = table.getColumnName(editColumnIndex);

    JComponent comp = (JComponent)table.getEditorComponent();
    final JTextComponent editor;
    if (comp instanceof JTextComponent text)
    {
      editor = text;
    }
    else if (comp instanceof NullableEditor nullableEditor)
    {
      editor = nullableEditor.getEditor();
    }
    else
    {
      editor = null;
    }

    // we only allow single selection when the lookup picker is invoked for a WbTable
    Map<String, Object> values = valueList.get(0);

    for (Map.Entry<String, Object> entry : values.entrySet())
    {
      String col = entry.getKey();
      String fkColumn = fkColumnMap.get(col);
      int colIndex = table.getColumnIndex(fkColumn);

      Object value = entry.getValue();
      if (fkColumn.equals(editColumn) && editor != null)
      {
        editor.setText(value == null ? "" : WbDateFormatter.getDisplayValue(value));
      }
      if (colIndex > -1)
      {
        table.setValueAt(value, row, colIndex);
      }
    }
  }

}
