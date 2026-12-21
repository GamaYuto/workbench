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

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

import workbench.sql.annotations.ColumnFilterAnnotation;

import workbench.util.SqlUtil;
import workbench.util.StringUtil;

/**
 * Creates the SELECT statement that displays the data of a table, optionally restricted
 * by the texts that were entered in the filter boxes below the column headers.
 *
 * The filter boxes search in the database, so that rows are found that are not part of
 * the rows that are already displayed.
 *
 * @see workbench.gui.components.ColumnFilterRow
 */
public class TableDataQuery
{
  private TableDataQuery()
  {
  }

  /**
   * Create the SELECT statement for the table including the annotation that displays the filter boxes.
   *
   * The table is part of the annotation, so that the filter boxes can create the statement again
   * with a WHERE condition. The statement does not contain a terminating semicolon.
   *
   * @param maxRows  the maximum number of rows, if &lt;= 0 all rows are selected
   * @param where    the condition for the WHERE clause (without the keyword), may be null
   */
  public static String buildSql(WbConnection con, TableIdentifier table, List<ColumnIdentifier> columns, int maxRows, String where)
  {
    TableSelectBuilder builder = new TableSelectBuilder(con, TableSelectBuilder.TABLEDATA_TEMPLATE_NAME);
    String sql = builder.getSelectForTableData(table, columns, true, maxRows, where);
    if (sql == null) return null;
    return "-- @" + ColumnFilterAnnotation.ANNOTATION + " " + table.getFullyQualifiedName(con) + "\n" + SqlUtil.trimSemicolon(sql);
  }

  /**
   * Create the WHERE condition (without the keyword) for the texts that were entered for the columns.
   *
   * Character columns are searched for the text anywhere in the value (ignoring the case).
   * Numeric columns are compared to the number if the text is a valid number.
   * Texts for other columns (e.g. dates) and blank texts are ignored.
   *
   * @param columns  the columns of the table
   * @param names    the names of the columns that have a text
   * @param texts    the texts (same order as the names)
   *
   * @return the condition or null if none of the texts can be used for a search in the database
   */
  public static String buildWhere(WbConnection con, List<ColumnIdentifier> columns, List<String> names, List<String> texts)
  {
    StringBuilder result = new StringBuilder();
    int count = Math.min(names.size(), texts.size());
    for (int i=0; i < count; i++)
    {
      String text = StringUtil.trimToNull(texts.get(i));
      ColumnIdentifier column = findColumn(columns, names.get(i));
      if (text == null || column == null) continue;

      String condition = getCondition(con, column, text);
      if (condition == null) continue;

      if (result.length() > 0) result.append(" AND ");
      result.append(condition);
    }
    return result.length() == 0 ? null : result.toString();
  }

  private static ColumnIdentifier findColumn(List<ColumnIdentifier> columns, String name)
  {
    if (name == null) return null;
    for (ColumnIdentifier col : columns)
    {
      if (name.equalsIgnoreCase(col.getColumnName())) return col;
    }
    return null;
  }

  private static String getCondition(WbConnection con, ColumnIdentifier column, String text)
  {
    String name = column.getColumnName();
    String colExpression = con == null ? name : con.getMetadata().quoteObjectname(name);
    int type = column.getDataType();

    if (SqlUtil.isCharacterTypeWithLength(type))
    {
      String pattern = "%" + text.toUpperCase(Locale.ROOT).replace("'", "''") + "%";
      return "UPPER(" + colExpression + ") LIKE '" + pattern + "'";
    }

    if (SqlUtil.isNumberType(type))
    {
      BigDecimal number = parseNumber(text);
      if (number == null) return null;
      return colExpression + " = " + number.toPlainString();
    }
    return null;
  }

  private static BigDecimal parseNumber(String text)
  {
    String value = text.trim();
    // accept a decimal comma if there is no decimal point
    if (value.indexOf('.') < 0 && value.indexOf(',') == value.lastIndexOf(','))
    {
      value = value.replace(',', '.');
    }
    try
    {
      return new BigDecimal(value);
    }
    catch (NumberFormatException nfe)
    {
      return null;
    }
  }
}
