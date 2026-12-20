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
package workbench.gui.filter;

import workbench.storage.filter.ColumnComparator;

/**
 * A wrapper class to display the operator for a comparator.
 */
public class ComparatorListItem
{
  private final ColumnComparator comparator;

  public ComparatorListItem(ColumnComparator comp)
  {
    comparator = comp;
  }

  @Override
  public String toString()
  {
    return comparator.getUserDisplay();
  }

  public ColumnComparator getComparator()
  {
    return comparator;
  }

  @Override
  public boolean equals(Object other)
  {
    if (other instanceof ComparatorListItem cli)
    {
      ColumnComparator otherComp = cli.comparator;
      return this.comparator.equals(otherComp);
    }
    return false;
  }

  @Override
  public int hashCode()
  {
    int hash = 7;
    hash = 11 * hash + (this.comparator != null ? this.comparator.hashCode() : 0);
    return hash;
  }
}
