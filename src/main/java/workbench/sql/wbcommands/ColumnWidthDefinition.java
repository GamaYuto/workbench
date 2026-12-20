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
package workbench.sql.wbcommands;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import workbench.db.ColumnIdentifier;

import workbench.util.StringUtil;

/**
 * Parse the argument for defining column widths for a fixed-width import file.
 *
 * @see WbImport#ARG_COL_WIDTHS
 */
public class ColumnWidthDefinition
{
  private Map<ColumnIdentifier, Integer> columnWidths;

  public ColumnWidthDefinition(String paramValue)
    throws MissingWidthDefinition
  {
    List<String> entries = StringUtil.stringToList(paramValue, ",", true, true);
    if (entries == null || entries.isEmpty())
    {
      return;
    }
    this.columnWidths = new HashMap<>();

    for (String def : entries)
    {
      String[] parms = def.split("=");

      if (parms == null || parms.length != 2)
      {
        throw new MissingWidthDefinition(def);
      }
      ColumnIdentifier col = new ColumnIdentifier(parms[0]);
      int width = StringUtil.getIntValue(parms[1], -1);
      if (width <= 0)
      {
        throw new MissingWidthDefinition(def);
      }
      this.columnWidths.put(col, Integer.valueOf(width));
    }
  }

  public Map<ColumnIdentifier, Integer> getColumnWidths()
  {
    return columnWidths;
  }
}
