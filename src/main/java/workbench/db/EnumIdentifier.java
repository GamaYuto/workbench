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
import java.util.ArrayList;
import java.util.List;

import workbench.util.SqlUtil;

/**
 * Representation of an enum type definition.
 *
 */
public class EnumIdentifier
  implements ComparableDbObject
{
  public static final String ENUM_TYPE = "ENUM";

  private final String catalog;
  private final String schema;
  private String enumName;
  private String remarks;
  private List<String> values;

  public EnumIdentifier(String dcatalog, String dschema, String name)
  {
    catalog = dcatalog;
    schema = dschema;
    enumName = name;
  }

  public void addEnumValue(String value)
  {
    if (value == null) return;
    if (this.values == null) values = new ArrayList<>();
    values.add(value);
  }

  public void addEnumValues(List<String> enumValues)
  {
    if (this.values == null) this.values = new ArrayList<>();
    this.values.addAll(enumValues.stream().filter(s -> s != null).toList());
  }

  public List<String> getValues()
  {
    return values;
  }

  @Override
  public String getCatalog()
  {
    return catalog;
  }

  @Override
  public String getSchema()
  {
    return schema;
  }

  @Override
  public String getObjectType()
  {
    return ENUM_TYPE;
  }

  @Override
  public void setName(String name)
  {
    this.enumName = name;
  }

  @Override
  public String getObjectName()
  {
    return enumName;
  }

  @Override
  public String getObjectName(WbConnection conn)
  {
    return enumName;
  }

  @Override
  public String getFullyQualifiedName(WbConnection conn)
  {
    return SqlUtil.fullyQualifiedName(conn, this);
  }

  @Override
  public String getObjectExpression(WbConnection conn)
  {
    return enumName;
  }

  @Override
  public CharSequence getSource(WbConnection con)
    throws SQLException
  {
    return con.getMetadata().getObjectSource(this);
  }

  @Override
  public String getDropStatement(WbConnection con, boolean cascade)
  {
    return null;
  }

  @Override
  public String getObjectNameForDrop(WbConnection con)
  {
    return getFullyQualifiedName(con);
  }

  @Override
  public String getComment()
  {
    return remarks;
  }

  @Override
  public void setComment(String cmt)
  {
    remarks = cmt;
  }

  @Override
  public boolean isComparableWith(DbObject other)
  {
    return (other instanceof EnumIdentifier);
  }

  @Override
  public boolean isEqualTo(DbObject other)
  {
    if (other instanceof EnumIdentifier id)
    {
      int mySize = values == null ? 0 : values.size();
      int otherSize = id.values == null ? 0 : id.values.size();
      if (mySize != otherSize) return false;
      return values.equals(id.values);
    }
    return false;
  }

  @Override
  public boolean supportsGetSource()
  {
    return true;
  }

}
