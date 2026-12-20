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

import workbench.resource.ResourceMgr;

import workbench.gui.components.DataStoreTableModel;
import workbench.gui.components.WbStatusLabel;


public class SummaryLabel
  extends WbStatusLabel
{

  public SummaryLabel(String text)
  {
    super(text);
  }

  public void showObjectListInfo(DataStoreTableModel model)
  {
    int filteredCount = model.getFilteredCount();
    int rowCount = model.getRowCount();
    int totalCount = filteredCount + rowCount;
    String info;
    if (filteredCount == 0)
    {
      info = ResourceMgr.getFormattedString("TxtTableListObjects", rowCount);
    }
    else
    {
      info = ResourceMgr.getFormattedString("TxtTableListFiltered", rowCount, totalCount);
    }
    this.setText(info);
  }

}
