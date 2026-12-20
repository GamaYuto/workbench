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

import workbench.resource.ResourceMgr;

import workbench.storage.ColumnData;
import workbench.storage.SqlLiteralFormatter;

import workbench.util.SqlUtil;

public class ContainsNotComparator
  extends ContainsComparator
{
  @Override
  public String getUserDisplay()
  {
    return getOperator();
  }

  @Override
  public String getOperator()
  {
    return ResourceMgr.getString("TxtOpContainsNot");
  }

  @Override
  public boolean evaluate(Object reference, Object value, boolean ignoreCase)
  {
    return !super.evaluate(reference, value, ignoreCase);
  }

  @Override
  public String getSQLLiteral(ColumnData data, SqlLiteralFormatter formatter)
  {
    if (data.getValue() == null) return null;
    return SqlUtil.quoteLiteral("%" + data.getValue().toString() + "%");
  }

}
