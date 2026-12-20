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
package workbench.db.exporter;

import workbench.storage.RowData;

import workbench.util.SqlUtil;

/**
 * Converts data from the database into a GitHub flavoured Markdown table.
 *
 * The header row is always written, because a Markdown table without a header is not valid.
 * The second row contains the column alignment: numeric columns are right aligned,
 * all other columns are left aligned.
 *
 * Because the rows are written one by one, the columns are not padded to a common width.
 *
 * @see MarkdownExportWriter
 */
public class MarkdownRowDataConverter
  extends RowDataConverter
{
  private static final String LEFT_ALIGNED = " :--- |";
  private static final String RIGHT_ALIGNED = " ---: |";

  private String lineEnding = "\n";

  public void setLineEnding(String ending)
  {
    if (ending != null) this.lineEnding = ending;
  }

  @Override
  public StringBuilder getStart()
  {
    int count = this.metaData.getColumnCount();
    StringBuilder header = new StringBuilder(count * 20);
    StringBuilder divider = new StringBuilder(count * 8);

    header.append('|');
    divider.append('|');
    for (int c=0; c < count; c++)
    {
      if (!includeColumnInExport(c)) continue;

      String name = SqlUtil.removeObjectQuotes(this.metaData.getColumnDisplayName(c));
      header.append(' ');
      header.append(escapeCell(name));
      header.append(" |");

      divider.append(SqlUtil.isNumberType(this.metaData.getColumnType(c)) ? RIGHT_ALIGNED : LEFT_ALIGNED);
    }
    header.append(lineEnding);
    header.append(divider);
    header.append(lineEnding);
    return header;
  }

  @Override
  public StringBuilder convertRowData(RowData row, long rowIndex)
  {
    int count = this.metaData.getColumnCount();
    StringBuilder result = new StringBuilder(count * 30);

    result.append('|');
    for (int c=0; c < count; c++)
    {
      if (!includeColumnInExport(c)) continue;

      String value = this.getValueAsFormattedString(row, c);
      if (value == null)
      {
        value = getNullDisplay();
      }
      result.append(' ');
      result.append(escapeCell(value));
      result.append(" |");
    }
    result.append(lineEnding);
    return result;
  }

  @Override
  public StringBuilder getEnd(long totalRows)
  {
    return new StringBuilder(0);
  }

  /**
   * Prepares a value to be used inside a cell of a Markdown table.
   *
   * <ul>
   *  <li>a pipe character is escaped with a backslash, as it would otherwise start a new cell</li>
   *  <li>a backslash directly in front of a pipe character is doubled, otherwise the escaped pipe
   *      would be interpreted as an escaped backslash followed by a column separator</li>
   *  <li>line breaks are replaced with &lt;br&gt; because a table row must be on a single line</li>
   * </ul>
   *
   * All other characters are left as they are, so that the values remain readable in the plain text file.
   *
   * @param value the value to escape, may be null
   * @return the escaped value, never null
   */
  public static String escapeCell(String value)
  {
    if (value == null) return "";

    int len = value.length();
    StringBuilder result = new StringBuilder(len + 8);
    for (int i=0; i < len; i++)
    {
      char c = value.charAt(i);
      switch (c)
      {
        case '|':
          result.append("\\|");
          break;
        case '\\':
          if (i + 1 < len && value.charAt(i + 1) == '|')
          {
            result.append("\\\\");
          }
          else
          {
            result.append(c);
          }
          break;
        case '\r':
          result.append("<br>");
          if (i + 1 < len && value.charAt(i + 1) == '\n')
          {
            i++;
          }
          break;
        case '\n':
          result.append("<br>");
          break;
        default:
          result.append(c);
      }
    }
    return result.toString();
  }
}
