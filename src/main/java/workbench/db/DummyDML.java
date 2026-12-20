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

import workbench.resource.Settings;

import workbench.storage.ResultInfo;

import workbench.sql.formatter.FormatterUtil;
import workbench.sql.formatter.WbSqlFormatter;

import workbench.util.SqlUtil;

public class DummyDML
  implements DbObject
{
  public static final String PROP_CONFIG_PREFIX = "workbench.sql.generate.dummydml.";
  public static final String PROP_CONFIG_MAKE_PREPARED = PROP_CONFIG_PREFIX + "prepared";
  public static final String PROP_CONFIG_GENERATE_LITERAL = PROP_CONFIG_PREFIX + "literal";
  public static final String PLACEHOLDER_COL_NAME = "${column_name}";
  public static final String PLACEHOLDER_TABLE_NAME = "${table_name}";

  /**
   * If a prepared statement is generated, add the column name as a comment next to the place holder.
   *
   * This only makes sense for INSERT statement.
   */
  protected boolean addColumnComment;

  protected boolean doFormat;
  protected boolean generatePreparedStatements;
  protected final TableIdentifier table;
  protected String lineEnd = Settings.getInstance().getInternalEditorLineEnding();

  private List<ColumnIdentifier> columns;

  protected DummyDML(TableIdentifier tbl)
  {
    this.table = tbl;
    this.generatePreparedStatements = Settings.getInstance().getBoolProperty(PROP_CONFIG_MAKE_PREPARED, false);
  }

  public DummyDML(TableIdentifier tbl, List<ColumnIdentifier> cols)
  {
    this.table = tbl;
    this.columns = new ArrayList<>(cols);
    this.generatePreparedStatements = Settings.getInstance().getBoolProperty(PROP_CONFIG_MAKE_PREPARED, false);
  }

  public void setDoFormatSql(boolean flag)
  {
    doFormat = flag;
  }

  public void setLineEnd(String lineEnd)
  {
    this.lineEnd = lineEnd;
  }

  @Override
  public String getComment()
  {
    return null;
  }

  @Override
  public void setComment(String c)
  {
  }

  @Override
  public String getCatalog()
  {
    return null;
  }

  @Override
  public String getFullyQualifiedName(WbConnection conn)
  {
    return getObjectExpression(conn);
  }

  @Override
  public String getObjectExpression(WbConnection conn)
  {
    return null;
  }

  @Override
  public String getObjectName()
  {
    if (table == null) return getObjectType(); // make sure something is returned to avoid "null" labels in the UI
    return table.getTableName();
  }

  @Override
  public String getObjectName(WbConnection conn)
  {
    return null;
  }

  @Override
  public String getDropStatement(WbConnection con, boolean cascade)
  {
    return null;
  }

  @Override
  public String getObjectNameForDrop(WbConnection con)
  {
    return null;
  }

  @Override
  public String getObjectType()
  {
    throw new UnsupportedOperationException("Must be implemented in a descendant");
  }

  @Override
  public String getSchema()
  {
    return null;
  }

  @Override
  public CharSequence getSource(WbConnection con)
    throws SQLException
  {
    throw new UnsupportedOperationException("Must be implemented in a descendant");
  }

  protected List<ColumnIdentifier> getColumns(WbConnection con)
    throws SQLException
  {
    if (columns != null) return columns;

    ResultInfo info = new ResultInfo(table, con);
    return info.getColumnList();
  }

  public String getTemplateConfigKey()
  {
    return PROP_CONFIG_PREFIX + getObjectType().toLowerCase() + ".value.template";
  }

  public String getTemplateConfigKeyForType(int jdbcType)
  {
    return getTemplateConfigKeyForType(SqlUtil.getTypeName(jdbcType).toLowerCase());
  }

  public String getTemplateConfigKeyForType(String type)
  {
    return PROP_CONFIG_PREFIX + getObjectType().toLowerCase() + ".value.template." + type;
  }

  public void setGeneratePreparedStatement(boolean flag)
  {
    generatePreparedStatements = flag;
  }

  protected String getValueString(ColumnIdentifier col)
  {
    return getValueString(col, -1);
  }

  protected String getValueString(ColumnIdentifier col, int colIndex)
  {
    if (generatePreparedStatements)
    {
      String value = "?";
      if (addColumnComment)
      {
        String comment = col.getColumnName();
        if (colIndex > -1)
        {
          comment = "Index: " + colIndex + " " + comment;
        }
        value = value + " /* " + comment + " */";
      }
      return value;
    }

    String baseTemplate = Settings.getInstance().getProperty(getTemplateConfigKey(), PLACEHOLDER_COL_NAME + "_value");

    String template = Settings.getInstance().getProperty(getTemplateConfigKeyForType(col.getDataType()), baseTemplate);
    String name = FormatterUtil.getIdentifier(SqlUtil.removeObjectQuotes(col.getColumnName()));
    boolean makeLiteralDefault = Settings.getInstance().getBoolProperty(PROP_CONFIG_GENERATE_LITERAL, true);

    String typeKey = PROP_CONFIG_GENERATE_LITERAL + "." + SqlUtil.getTypeName(col.getDataType()).toLowerCase();
    boolean makeLiteral = Settings.getInstance().getBoolProperty(typeKey, makeLiteralDefault);

    String value = template.replace(PLACEHOLDER_COL_NAME, name);
    if (table != null)
    {
      value = value.replace(PLACEHOLDER_TABLE_NAME, FormatterUtil.getIdentifier(table.getRawTableName()));
    }

    if (makeLiteral)
    {
      int type = col.getDataType();
      if (SqlUtil.isCharacterType(type))
      {
        value = "'" + value + "'";
      }
    }
    return value;
  }

  protected String getColumnName(ColumnIdentifier col, WbConnection dbConnection)
  {
    String name = dbConnection.getMetadata().quoteObjectname(col.getColumnName());
    return FormatterUtil.getIdentifier(name);
  }

  protected String formatSql(String sql, WbConnection con)
  {
    if (doFormat)
    {
      WbSqlFormatter f = new WbSqlFormatter(sql, con);
      if (con != null)
      {
        f.setCatalogSeparator(con.getMetadata().getCatalogSeparator());
        f.setSchemaSeparator(con.getMetadata().getSchemaSeparator());
      }
      return f.getFormattedSql();
    }
    return sql;
  }

  @Override
  public boolean supportsGetSource()
  {
    return true;
  }

}
