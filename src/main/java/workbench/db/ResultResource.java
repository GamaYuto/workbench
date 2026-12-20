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
package workbench.db;

/**
 * A container that holds a ResultSet and its corresponding Statement.
 *
 * This is necessary because not every JDBC driver properly implements ResultSet.getStatement().
 *
 * This enables handing out a ResultSet to a caller, where the caller can also close
 * the statement when the ResultSet is processed.
 */
import java.sql.ResultSet;
import java.sql.Statement;

public class ResultResource
  implements AutoCloseable
{
  private final Statement stmt;
  private final ResultSet rs;

  public ResultResource(ResultSet rs)
  {
    this(null, rs);
  }

  public ResultResource(Statement stmt, ResultSet rs)
  {
    this.stmt = stmt;
    this.rs = rs;
  }

  public Statement getStatement()
  {
    return stmt;
  }

  public ResultSet getResultSet()
  {
    return rs;
  }

  @Override
  public void close()
  {
    JdbcUtils.closeAll(rs, stmt);
  }

}
