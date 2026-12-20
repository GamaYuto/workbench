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

import java.util.Map;

public class AndExpression
  extends ComplexExpression
{

  @Override
  public boolean evaluate(Map<String, Object> columnValues)
  {
    for (FilterExpression expr : filter)
    {
      if (!expr.evaluate(columnValues)) return false;
    }
    return true;
  }

  @Override
  public boolean equals(Object other)
  {
    if (other instanceof AndExpression)
    {
      return super.equals(other);
    }
    else
    {
      return false;
    }
  }

  @Override
  public String toString()
  {
    StringBuilder value = new StringBuilder();
    for (FilterExpression expr : filter)
    {
      if (value.length() > 0) value.append(" AND ");
      value.append(expr.toString());
    }
    return value.toString();
  }

}
