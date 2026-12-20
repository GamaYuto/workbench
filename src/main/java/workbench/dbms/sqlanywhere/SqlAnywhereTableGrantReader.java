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

import java.sql.PreparedStatement;
import java.sql.SQLException;

import workbench.db.ResultResource;
import workbench.db.TableGrantReader;
import workbench.db.WbConnection;

public class SqlAnywhereTableGrantReader
  extends TableGrantReader
{

  private final String query =
    """
    select gr.user_name as GRANTOR,
           usr.user_name as GRANTEE,
           case cp.privilege_type
              when 16 then 'REFERENCES'
              when 8 then 'UPDATE'
              when 1 then 'SELECT'
           end as PRIVILEGE,
           col.COLUMN_NAME,
           cp.IS_GRANTABLE
    from sys.syscolperm cp
      join sys.systable tbl on tbl.table_id = cp.table_id
      join sys.sysuser own on own.user_id = tbl.creator
      join sys.sysuser gr on gr.user_id = cp.grantor
      join sys.systabcol col on col.table_id = tbl.table_id and col.column_id = cp.column_id
      join sys.sysuser usr on usr.user_id = cp.grantee
    where own.user_name = ?
      and tbl.table_name = ?
    """;

  @Override
  protected ResultResource getColumnPrivileges(WbConnection conn, String catalog, String schema, String tableName)
    throws SQLException
  {
    // The Sybase jConnect driver always returns an empty result when calling DatabaseMetaData.getColumnPrivileges()
    // even if there are column level grants present. So we need to use our own statement.
    final PreparedStatement pstmt = conn.getSqlConnection().prepareStatement(query);
    pstmt.setString(1, schema);
    pstmt.setString(2, tableName);
    return new ResultResource(pstmt, pstmt.executeQuery());
  }

}
