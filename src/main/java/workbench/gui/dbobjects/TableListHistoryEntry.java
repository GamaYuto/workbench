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
package workbench.gui.dbobjects;

import workbench.db.TableIdentifier;
import workbench.util.StringUtil;


public class TableListHistoryEntry
{

  private TableIdentifier selectedTable;
  private String regexFilter;
  private int selectedDetailTab;

  public TableListHistoryEntry(TableIdentifier tbl, String filter, int selectedTab)
  {
    selectedTable = tbl;
    if (StringUtil.isNotBlank(filter))
    {
      regexFilter = filter;
    }
    selectedDetailTab = selectedTab;
  }

  public String getRegexFilter()
  {
    return regexFilter;
  }

  public int getSelectedTab()
  {
    return selectedDetailTab;
  }

  public TableIdentifier getSelectedTable()
  {
    return selectedTable;
  }

}
