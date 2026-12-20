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
package workbench.storage.filter;

public class IsNotNullComparator
  implements ColumnComparator
{

  @Override
  public String getValueExpression(Object value)
  {
    return (value == null ? "" : value.toString());
  }

  @Override
  public String getOperator()
  {
    return "IS NOT NULL";
  }

  @Override
  public String getUserDisplay()
  {
    return getOperator();
  }

  @Override
  public boolean needsValue()
  {
    return false;
  }

  @Override
  public boolean validateInput(Object value)
  {
    return true;
  }

  @Override
  public boolean comparesEquality()
  {
    return false;
  }

  @Override
  public boolean evaluate(Object reference, Object value, boolean ignoreCase)
  {
    return (value != null);
  }

  @Override
  public boolean supportsType(Class valueClass)
  {
    return true;
  }

  @Override
  public boolean supportsIgnoreCase()
  {
    return false;
  }

  @Override
  public boolean equals(Object other)
  {
    return (other.getClass().equals(this.getClass()));
  }
}
