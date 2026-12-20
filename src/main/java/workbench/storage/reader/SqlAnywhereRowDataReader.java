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

package workbench.storage.reader;

import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;

import workbench.dbms.sqlanywhere.SqlAnywhereDataTypeResolver;

import workbench.db.ColumnIdentifier;
import workbench.db.WbConnection;

import workbench.storage.ResultInfo;

public class SqlAnywhereRowDataReader
    extends RowDataReader
{
  private final Set<Integer> uuidColumns = new HashSet<>();

  public SqlAnywhereRowDataReader(ResultInfo info, WbConnection conn)
  {
    super(info, conn);
    for (int i=0; i < info.getColumnCount(); i++)
    {
      ColumnIdentifier col = info.getColumn(i);
      if (SqlAnywhereDataTypeResolver.isUUIDType(col.getDbmsType()))
      {
        uuidColumns.add(i+1);
      }
    }
  }

  @Override
  public Object readColumnData(ResultHolder rs, int type, int column, boolean trimCharData)
    throws SQLException
  {
    if (uuidColumns.contains(column))
    {
      return rs.getString(column);
    }
    return super.readColumnData(rs, type, column, trimCharData);
  }

}
