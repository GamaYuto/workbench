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

import java.util.ArrayList;
import java.util.List;

import workbench.db.ColumnIdentifier;

public class ValueFilter
  implements ImportValueModifier
{
  private final List<ImportValueModifier> modifiers = new ArrayList<>();

  @Override
  public int getSize()
  {
    int size = 0;
    for (ImportValueModifier modifier : modifiers)
    {
      size += modifier.getSize();
    }
    return size;
  }

  @Override
  public String modifyValue(ColumnIdentifier column, String value)
  {
    for (ImportValueModifier modifier : modifiers)
    {
      value = modifier.modifyValue(column, value);
    }
    return value;
  }

  /**
   * Adds a column modifier.
   * The modifiers are called in the order how they are added.
   *
   * @param modifier
   */
  public void addColumnModifier(ImportValueModifier modifier)
  {
    this.modifiers.add(modifier);
  }

}
