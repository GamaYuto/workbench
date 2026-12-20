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
package workbench.dbms.firebird;

import workbench.db.DataTypeResolver;

import workbench.util.SqlUtil;

public class FirebirdTypeResolver
  implements DataTypeResolver
{
  @Override
  public String getSqlTypeDisplay(String dbmsName, int sqlType, int size, int digits)
  {
    if ("int128".equalsIgnoreCase(dbmsName)) return dbmsName;
    return SqlUtil.getSqlTypeDisplay(dbmsName, sqlType, size, digits);
  }

  @Override
  public int fixColumnType(int type, String dbmsType)
  {
    return type;
  }

  @Override
  public String getColumnClassName(int type, String dbmsType)
  {
    return null;
  }

}
