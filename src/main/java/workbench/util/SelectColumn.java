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
package workbench.util;

import java.util.List;


public class SelectColumn
  extends Alias
{
  private String baseTable;
  private int resultIndex = -1;

  public SelectColumn(String value)
  {
    super(value);
    List<String> elements = StringUtil.stringToList(getObjectName(), ".", true, true, false, true);
    if (elements.size() > 1)
    {
      StringBuilder s = new StringBuilder(value.length());
      for (int i=0; i < elements.size() - 1; i++)
      {
        if (i > 0) s.append('.');
        s.append(elements.get(i));
      }
      baseTable = s.toString();
      objectName = elements.get(elements.size() - 1);
    }
  }

  public int getIndexInResult()
  {
    return resultIndex;
  }

  public void setIndexInResult(int resultIndex)
  {
    this.resultIndex = resultIndex;
  }


  public void setColumnTable(String table)
  {
    this.baseTable = table;
  }

  /**
   * Returns the table associated with this column. If the column expresssion did not specify a table,
   * null is returned.
   *
   */
  public String getColumnTable()
  {
    return baseTable;
  }
}
