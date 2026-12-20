/*
 * This file is part of SQL Workbench/J, https://www.sql-workbench.eu
 *
 * Copyright 2002-2026 Thomas Kellerer.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * You may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

package workbench.dbms.sqlanywhere;

import java.sql.Types;

import workbench.db.DataTypeResolver;

import workbench.util.SqlUtil;

public class SqlAnywhereDataTypeResolver
  implements DataTypeResolver
{
  public static final String UUID_TYPE_NAME = "UNIQUEIDENTIFIER";

  @Override
  public String getSqlTypeDisplay(String dbmsName, int sqlType, int size, int digits)
  {
    return SqlUtil.getSqlTypeDisplay(dbmsName, sqlType, size, digits);
  }

  @Override
  public int fixColumnType(int type, String dbmsType)
  {
    if (isUUIDType(dbmsType))
    {
      // prevent treating UUID columns as blobs
      return Types.OTHER;
    }
    return type;
  }

  @Override
  public String getColumnClassName(int type, String dbmsType)
  {
    if (isUUIDType(dbmsType))
    {
      return String.class.getName();
    }
    return null;
  }

  public static boolean isUUIDType(String dbmsType)
  {
    return UUID_TYPE_NAME.equalsIgnoreCase(dbmsType);
  }
}
