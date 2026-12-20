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

import java.util.Collection;

/**
 * A ViewGrantReader that uses the JDBC API to retrieve the grants.
 *
 * This works for JDBC drivers that return view grants when calling
 * {@DatabaseMetaData#getTablePrivileges(String, String, String)}
 */
public class JdbcViewGrantReader
  extends ViewGrantReader
{
  private final TableGrantReader grantReader = new TableGrantReader();

  @Override
  public Collection<GrantItem> getViewGrants(WbConnection dbConnection, TableIdentifier viewName)
  {
    return grantReader.getTableGrants(dbConnection, viewName);
  }

  @Override
  public String getViewGrantSql()
  {
    // not needed.
    return null;
  }

}
