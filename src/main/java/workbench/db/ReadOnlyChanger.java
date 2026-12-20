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
package workbench.db;

import java.sql.SQLException;

import workbench.dbms.postgres.PostgresReadOnlyChanger;

public interface ReadOnlyChanger
{
  void setReadOnly(WbConnection conn, boolean flag)
    throws SQLException;

  public static class Factory
  {
    public static ReadOnlyChanger createChanger(WbConnection conn)
    {
      switch (DBID.fromConnection(conn))
      {
        case Postgres:
          return new PostgresReadOnlyChanger();
        default:
          return DEFAULT_CHANGER;
      }
    }
  }
  public static ReadOnlyChanger DEFAULT_CHANGER = (WbConnection conn, boolean flag) ->
  {
    if (conn != null && conn.getSqlConnection().isReadOnly() != flag)
    {
      // this property can not be changed while a transaction is running
      // so we have to end any pending transaction
      if (!conn.getAutoCommit()) conn.rollbackSilently();
      conn.getSqlConnection().setReadOnly(flag);
    }
  };

}
