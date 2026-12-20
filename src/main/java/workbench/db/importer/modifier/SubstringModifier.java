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
package workbench.db.importer.modifier;

import java.util.HashMap;
import java.util.Map;

import workbench.db.ColumnIdentifier;

public class SubstringModifier
  implements ImportValueModifier
{
  private final Map<ColumnIdentifier, ColumnValueSubstring> limits =  new HashMap<>();

  @Override
  public int getSize()
  {
    return limits.size();
  }

  /**
   * Define substring limits for a column.
   * An existing mapping for that column will be overwritten.
   *
   * @param col the column for which to apply the substring
   * @param start the start of the substring
   * @param end the end of the substring
   */
  public void addDefinition(ColumnIdentifier col, int start, int end)
  {
    ColumnValueSubstring s = new ColumnValueSubstring(start, end);
    this.limits.put(col.createCopy(), s);
  }

  @Override
  public String modifyValue(ColumnIdentifier col, String value)
  {
    ColumnValueSubstring s = this.limits.get(col);
    if (s != null)
    {
      return s.getSubstring(value);
    }
    return value;
  }

  /**
   * For testing purposes to allow access to the actual "modifier"
   */
  public ColumnValueSubstring getSubstring(ColumnIdentifier col)
  {
    return this.limits.get(col);
  }

}

