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
package workbench.dbms.mysql;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import workbench.db.DefaultViewReader;
import workbench.db.DropType;
import workbench.db.JdbcUtils;
import workbench.db.NoConfigException;
import workbench.db.TableDefinition;
import workbench.db.WbConnection;

public class MySQLViewReader
  extends DefaultViewReader
{

  public MySQLViewReader(WbConnection con)
  {
    super(con);
  }

  @Override
  protected CharSequence createFullViewSource(TableDefinition view, DropType dropType, boolean includeCommit)
    throws SQLException, NoConfigException
  {
    if (!this.connection.getDbSettings().getUseMySQLShowCreate("view"))
    {
      return super.createFullViewSource(view, dropType, includeCommit);
    }

    String source = null;
    Statement stmt = null;
    ResultSet rs = null;
    try
    {
      String viewName = view.getTable().getFullyQualifiedName(connection);
      stmt = connection.createStatementForQuery();
      rs = stmt.executeQuery("show create view " + viewName);
      if (rs.next())
      {
        source = rs.getString(2);
      }
      if (dropType != DropType.none && source != null)
      {
        source  = "drop view " + viewName + ";\n\n" + source;
      }
    }
    finally
    {
      JdbcUtils.closeAll(rs, stmt);
    }
    return source;
  }
}
