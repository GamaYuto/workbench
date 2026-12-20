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

import workbench.db.sqltemplates.TemplateHandler;

import workbench.util.StringUtil;

/**
 * Represents a table level constraint.
 *
 * @see ConstraintType
 */
public class TableConstraint
  extends ConstraintDefinition
  implements Comparable<TableConstraint>, DbObject
{
  public static final String NAME_PLACEHOLDER = "%constraintname%";
  public static final String EXPR_PLACEHOLDER = "%expression%";

  private String expression;
  private String checkConstraintTemplate;
  private TableIdentifier constraintTable;
  private IndexDefinition constraintIndex;

  public static TableConstraint createUniqueConstraint(TableIdentifier table, String name, String expression)
  {
    TableConstraint cons = new TableConstraint(table, name, expression);
    cons.setConstraintType(ConstraintType.Unique);
    return cons;
  }

  public TableConstraint(String constraintName, String expr)
  {
    this(null, constraintName, expr, null);
  }

  public TableConstraint(TableIdentifier table, String constraintName, String expr)
  {
    this(table, constraintName, expr, null);
  }

  public TableConstraint(TableIdentifier table, String constraintName, String expr, String sqlTemplate)
  {
    super(constraintName);
    constraintTable = table == null ? null : table.createCopy();
    expression = StringUtil.trimToNull(expr);
    checkConstraintTemplate = StringUtil.trimToNull(sqlTemplate);
    setConstraintType(ConstraintType.Check);

    // this is for Postgres
    if (expression != null && expression.toLowerCase().startsWith("exclude"))
    {
      setConstraintType(ConstraintType.Exclusion);
    }
  }

  public IndexDefinition getConstraintIndex()
  {
    return constraintIndex;
  }

  public void setConstraintIndex(IndexDefinition index)
  {
    this.constraintIndex = index;
  }

  public String getExpression()
  {
    return expression;
  }

  @Override
  public int compareTo(TableConstraint other)
  {
    if (other == null) return -1;
    if (isSystemName() && other.isSystemName())
    {
      return StringUtil.compareStrings(this.expression, other.expression, false);
    }
    int c = StringUtil.compareStrings(this.getConstraintName(), other.getConstraintName(), true);
    if (c == 0)
    {
      c = StringUtil.compareStrings(this.expression, other.expression, false);
    }
    return c;
  }

  @Override
  public int hashCode()
  {
    int hash = 5;
    hash = 19 * hash + (this.expression != null ? this.expression.hashCode() : 0);
    return hash;
  }

  public boolean expressionIsEqual(TableConstraint other)
  {
    if (other == null) return false;
    return StringUtil.equalString(expression, other.expression);
  }

  @Override
  public boolean equals(Object other)
  {
    if (other instanceof TableConstraint tableConstraint)
    {
      return compareTo(tableConstraint) == 0;
    }
    return false;
  }

  @Override
  public String toString()
  {
    return getSql();
  }

  public boolean isUniqueConstraint()
  {
    return ConstraintType.Unique == getConstraintType() || (this.constraintIndex != null && this.constraintIndex.isUniqueConstraint());
  }

  public String getSql()
  {
    if (this.checkConstraintTemplate != null)
    {
      return replaceTemplate();
    }

    StringBuilder result = new StringBuilder(50);

    if (StringUtil.isNotBlank(getConstraintName()) && !isSystemName())
    {
      result.append("CONSTRAINT ");
      result.append(getConstraintName());
      result.append(' ');
    }

    // Check if the returned expression already includes the CHECK keyword
    // PostgreSQL 9.0 supports "exclusion constraint which start with EXCLUDE
    // in that case the keyword CHECK may not be added either.
    if (this.getConstraintType() == ConstraintType.Check && !expression.toLowerCase().startsWith("check"))
    {
      result.append("CHECK ");
    }
    result.append(expression);
    return result.toString();
  }

  private String replaceTemplate()
  {
    String sql = this.checkConstraintTemplate;

    String name = getConstraintName();
    if (StringUtil.isBlank(name))
    {
      sql = sql.replaceFirst("(?i)CONSTRAINT\\s+" + NAME_PLACEHOLDER, "");
    }
    else
    {
      sql = sql.replace(NAME_PLACEHOLDER, name);
    }
    sql = sql.replace(EXPR_PLACEHOLDER, expression);
    return sql;
  }

  @Override
  public String getCatalog()
  {
    return constraintTable == null ? null : constraintTable.getCatalog();
  }

  @Override
  public String getSchema()
  {
    return constraintTable == null ? null : constraintTable.getSchema();
  }

  @Override
  public String getObjectType()
  {
    return "CONSTRAINT";
  }

  @Override
  public String getObjectName()
  {
    return getConstraintName();
  }

  @Override
  public String getObjectName(WbConnection conn)
  {
    return getConstraintName();
  }

  @Override
  public String getObjectExpression(WbConnection conn)
  {
    return null;
  }

  @Override
  public String getFullyQualifiedName(WbConnection conn)
  {
    return null;
  }

  @Override
  public CharSequence getSource(WbConnection con)
    throws SQLException
  {
    if (this.constraintTable == null)
    {
      return getSql();
    }
    String template = con.getDbSettings().getAddTableConstraint();
    String ddl = TemplateHandler.replaceTablePlaceholder(template, constraintTable, con);
    ddl = TemplateHandler.replacePlaceholder(ddl, MetaDataSqlManager.CONSTRAINT_NAME_PLACEHOLDER, getConstraintName(), false);
    ddl = TemplateHandler.replacePlaceholder(ddl, "%constraint_expression%", expression, false);
    ddl = TemplateHandler.replacePlaceholder(ddl, "%constraint_definition%", getSql(), false);
    return ddl + ";";
  }

  @Override
  public String getObjectNameForDrop(WbConnection con)
  {
    return getConstraintName();
  }

  @Override
  public String getDropStatement(WbConnection con, boolean cascade)
  {
    String template = con.getDbSettings().getDropConstraint(constraintTable.getObjectType());
    String drop = TemplateHandler.replaceTablePlaceholder(template, constraintTable, con);
    drop = TemplateHandler.replacePlaceholder(drop, MetaDataSqlManager.CONSTRAINT_NAME_PLACEHOLDER, getConstraintName(), false);
    if (cascade)
    {
      drop = TemplateHandler.replacePlaceholder(drop, MetaDataSqlManager.CASCADE_PLACEHOLDER, "CASCADE", false);
    }
    else
    {
      drop = TemplateHandler.removePlaceholder(drop, MetaDataSqlManager.CASCADE_PLACEHOLDER, false);
    }
    return drop + ";";
  }

  @Override
  public boolean supportsGetSource()
  {
    return true;
  }

}
