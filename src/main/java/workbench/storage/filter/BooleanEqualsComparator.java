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

import workbench.util.StringUtil;

public class BooleanEqualsComparator
  implements ColumnComparator
{

  @Override
  public boolean supportsIgnoreCase()
  {
    return false;
  }

  @Override
  public String getValueExpression(Object value)
  {
    return (value == null ? "" : value.toString());
  }

  @Override
  public String getOperator()
  {
    return "=";
  }

  @Override
  public String getUserDisplay()
  {
    return "equals";
  }

  @Override
  public boolean needsValue()
  {
    return true;
  }

  @Override
  public boolean comparesEquality()
  {
    return true;
  }

  @Override
  public boolean evaluate(Object reference, Object value, boolean ignoreCase)
  {
    if (reference == null || value == null)
    {
      return false;
    }

    Boolean refValue = null;
    Boolean compare = null;

    if (reference instanceof Boolean b)
    {
      refValue = b;
    }

    if (value instanceof Boolean b)
    {
      compare = b;
    }

    if (reference instanceof String str)
    {
      refValue = StringUtil.stringToBool(str);
    }

    if (value instanceof String str)
    {
      compare = StringUtil.stringToBool(str);
    }
    if (refValue == null || compare == null) return false;

    return refValue.booleanValue() == compare.booleanValue();
  }

  @Override
  public boolean supportsType(Class valueClass)
  {
    return Boolean.class.isAssignableFrom(valueClass);
  }

  @Override
  public boolean equals(Object other)
  {
    return (other.getClass().equals(this.getClass()));
  }

  @Override
  public boolean validateInput(Object value)
  {
    return value == null ? false : StringUtil.isNumber(value.toString());
  }

}
