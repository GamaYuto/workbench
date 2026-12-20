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

import java.sql.SQLException;

import workbench.db.DbObject;
import workbench.db.WbConnection;

public class SqlAnywhereMutex
  implements DbObject
{
  public static final String MUTEX_TYPE = "MUTEX";
  private String catalog;
  private String name;
  private String owner;
  private String scope;

  public SqlAnywhereMutex(String catalog, String schema, String name)
  {
    this.catalog = catalog;
    this.name = name;
    this.owner = schema;
  }

  @Override
  public void setCatalog(String catalog)
  {
    this.catalog = catalog;
  }

  @Override
  public String getCatalog()
  {
    return catalog;
  }

  public String getScope()
  {
    return scope;
  }

  public void setScope(String scope)
  {
    this.scope = scope;
  }

  @Override
  public String getSchema()
  {
    return owner;
  }

  @Override
  public void setSchema(String schema)
  {
    this.owner = schema;
  }

  @Override
  public String getObjectType()
  {
    return MUTEX_TYPE;
  }

  @Override
  public String getObjectName()
  {
    return name;
  }

  @Override
  public String getObjectName(WbConnection conn)
  {
    return name;
  }

  @Override
  public CharSequence getSource(WbConnection con)
    throws SQLException
  {
    return buildSource(con);
  }

  public String buildSource(WbConnection con)
  {
    return "CREATE OR REPLACE MUTEX " + getFullyQualifiedName(con) + " SCOPE " + scope + ";";
  }

  @Override
  public String getObjectNameForDrop(WbConnection con)
  {
    return getFullyQualifiedName(con);
  }

  @Override
  public String getComment()
  {
    return null;
  }

  @Override
  public void setComment(String cmt)
  {
  }

  @Override
  public void setName(String name)
  {
    this.name = name;
  }

  @Override
  public String getDropStatement(WbConnection con, boolean cascade)
  {
    return null;
  }

  @Override
  public boolean supportsGetSource()
  {
    return true;
  }

}
