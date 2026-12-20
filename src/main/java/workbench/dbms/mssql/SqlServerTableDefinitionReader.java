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
package workbench.dbms.mssql;

import workbench.db.JdbcTableDefinitionReader;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

public class SqlServerTableDefinitionReader
  extends JdbcTableDefinitionReader
{
  public SqlServerTableDefinitionReader(WbConnection conn)
  {
    super(conn);
  }

  @Override
  public String getCatalogToUse(TableIdentifier toRead)
  {
    if (toRead == null) return null;

    if (toRead.getRawTableName().startsWith("#"))
    {
      return "tempdb";
    }
    return super.getCatalogToUse(toRead);
  }

  @Override
  public String getSchemaToUse(TableIdentifier toRead)
  {
    if (toRead == null) return null;
    if (toRead.getRawTableName().startsWith("#"))
    {
      return null;
    }
    return super.getSchemaToUse(toRead);
  }

}
