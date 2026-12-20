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
package workbench.dbms.sybase;

import workbench.db.AbstractConstraintReader;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

/**
 * Constraint reader for Adaptive Server Anywhere.
 */
public class SybaseConstraintReader
  extends AbstractConstraintReader
{
  private final String TABLE_SQL =
      "select chk.check_defn \n" +
      "from syscheck chk, sysconstraint cons, systable tbl \n" +
      "where chk.check_id = cons.constraint_id \n" +
      "and   cons.constraint_type = 'T' \n" +
      "and   cons.table_id = tbl.table_id \n" +
      "and   tbl.table_name = ? \n";

  public SybaseConstraintReader(WbConnection conn)
  {
    super(conn.getDbId());
  }

  @Override
  public String getColumnConstraintSql(TableIdentifier tbl)
  {
    return null;
  }

  @Override
  public String getTableConstraintSql(TableIdentifier tbl)
  {
    return TABLE_SQL;
  }

  @Override
  public int getIndexForTableNameParameter()
  {
    return 1;
  }
}
