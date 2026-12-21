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
package workbench.ai;

import java.util.Objects;

import workbench.util.StringUtil;

/**
 * The place in the database that is described for the AI: a schema (or a catalog if the DBMS has no schemas).
 */
public class SchemaTarget
{
  /** Used while the real schema is not known yet. */
  public static final SchemaTarget UNKNOWN = new SchemaTarget(null, null);

  private final String catalog;
  private final String schema;

  public SchemaTarget(String catalog, String schema)
  {
    this.catalog = StringUtil.isBlank(catalog) ? null : catalog;
    this.schema = StringUtil.isBlank(schema) ? null : schema;
  }

  public String getCatalog()
  {
    return catalog;
  }

  public String getSchema()
  {
    return schema;
  }

  public boolean isEmpty()
  {
    return catalog == null && schema == null;
  }

  /**
   * The name that is shown to the user.
   */
  public String getDisplayName()
  {
    if (schema != null) return schema;
    if (catalog != null) return catalog;
    return "";
  }

  @Override
  public boolean equals(Object o)
  {
    if (this == o) return true;
    if (!(o instanceof SchemaTarget)) return false;
    SchemaTarget other = (SchemaTarget)o;
    return Objects.equals(catalog, other.catalog) && Objects.equals(schema, other.schema);
  }

  @Override
  public int hashCode()
  {
    return Objects.hash(catalog, schema);
  }

  @Override
  public String toString()
  {
    return getDisplayName();
  }
}
