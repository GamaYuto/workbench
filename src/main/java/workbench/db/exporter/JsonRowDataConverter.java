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

import java.util.regex.Pattern;

import workbench.resource.Settings;

import workbench.db.TableIdentifier;

import workbench.storage.RowData;

import workbench.util.CharacterRange;
import workbench.util.StringUtil;
import workbench.util.WbDateFormatter;
import workbench.util.WbFile;
import workbench.util.WbNumberFormatter;

/**
 * Converts data from the database into JSON format.
 *
 */
public class JsonRowDataConverter
  extends RowDataConverter
{
  private static final Pattern JSON_NUMBER = Pattern.compile("-?(0|[1-9][0-9]*)(\\.[0-9]+)?([eE][+-]?[0-9]+)?");

  private boolean useResultName;
  private boolean typedValues;

  public JsonRowDataConverter()
  {
    defaultDateFormatter = new WbDateFormatter(StringUtil.ISO_DATE_FORMAT);
    defaultTimestampFormatter = new WbDateFormatter(StringUtil.ISO_TIMESTAMP_FORMAT);
    defaultNumberFormatter = new WbNumberFormatter(-1, '.');
    defaultTimeFormatter = new WbDateFormatter("HH:mm:ss");
    useResultName = Settings.getInstance().getBoolProperty("workbench.export.json.default.include.resultname", false);
  }

  public void setUseResultName(boolean flag)
  {
    useResultName = flag;
  }

  /**
   * Controls how values are written.
   *
   * By default (false) every value that is not NULL is written as a JSON string, this is what the export
   * has always done. If this is enabled, numbers are written as JSON numbers, boolean values as
   * <tt>true</tt> or <tt>false</tt> and NULL as <tt>null</tt>. All other values are written as strings.
   * In this mode the names and the values are also escaped completely (including backslashes),
   * so that the result is always valid JSON.
   *
   * @param flag true to write typed values
   */
  public void setTypedValues(boolean flag)
  {
    typedValues = flag;
  }

  /**
   * Quote a text as a JSON string, including all necessary escape sequences.
   *
   * @param value the text to quote, may be null
   * @return the quoted text including the surrounding double quotes, never null
   */
  public static String quoteJsonString(String value)
  {
    if (value == null) return "null";

    int len = value.length();
    StringBuilder result = new StringBuilder(len + 2);
    result.append('"');
    for (int i=0; i < len; i++)
    {
      char c = value.charAt(i);
      switch (c)
      {
        case '"':
          result.append("\\\"");
          break;
        case '\\':
          result.append("\\\\");
          break;
        case '\n':
          result.append("\\n");
          break;
        case '\r':
          result.append("\\r");
          break;
        case '\t':
          result.append("\\t");
          break;
        case '\b':
          result.append("\\b");
          break;
        case '\f':
          result.append("\\f");
          break;
        default:
          if (c < 0x20)
          {
            result.append(String.format("\\u%04x", (int)c));
          }
          else
          {
            result.append(c);
          }
      }
    }
    result.append('"');
    return result.toString();
  }

  /**
   * Convert a value to a JSON literal depending on its Java type.
   *
   * @param raw        the value as it was retrieved from the database
   * @param formatted  the value formatted for the output (the formatted version is used for numbers and for everything that is not a number or boolean)
   * @return the JSON literal for the value
   */
  public static String toTypedJsonValue(Object raw, String formatted)
  {
    if (raw == null || formatted == null) return "null";

    if (raw instanceof Boolean flag)
    {
      return flag.booleanValue() ? "true" : "false";
    }

    if (raw instanceof Number && JSON_NUMBER.matcher(formatted).matches())
    {
      // NaN and Infinity are not valid JSON numbers, they do not match the pattern and are written as strings
      return formatted;
    }
    return quoteJsonString(formatted);
  }

  @Override
  public StringBuilder getStart()
  {
    String resultName = getResultName();

    StringBuilder header = new StringBuilder(20);
    if (StringUtil.isBlank(resultName))
    {
      // no result name, write an array directly, not wrapped into an object
      header.append("[\n");
    }
    else
    {
      header.append("{\n  \"");
      header.append(resultName.toLowerCase());
      header.append("\":\n  [\n");
    }
    return header;
  }

  private String getResultName()
  {
    if (!useResultName)
    {
      return null;
    }

    if (exporter != null && exporter.getResultName() != null)
    {
      return exporter.getResultName();
    }

    TableIdentifier updateTable = this.metaData.getUpdateTable();
    if (updateTable != null)
    {
      return updateTable.getRawTableName();
    }
    else if (getOutputFile() != null)
    {
      WbFile f = new WbFile(getOutputFile());
      return f.getFileName();
    }
    return null;
  }

  private boolean hasObjectWrapper()
  {
    return StringUtil.isNotBlank(getResultName());
  }

  @Override
  public StringBuilder getEnd(long totalRows)
  {
    StringBuilder end = new StringBuilder(10);

    if (hasObjectWrapper())
    {
      end.append("\n  ]\n}");
    }
    else
    {
      end.append("\n]");
    }
    return end;
  }

  @Override
  public StringBuilder convertRowData(RowData row, long rowIndex)
  {
    int count = this.metaData.getColumnCount();

    StringBuilder result = new StringBuilder(count * 30);

    String indent = hasObjectWrapper() ? "    " : "  ";
    int currentColIndex = 0;

    if (rowIndex > 0)
    {
      result.append(",\n");
    }
    result.append(indent);
    result.append("{");
    for (int c=0; c < count; c++)
    {
      if (!this.includeColumnInExport(c)) continue;

      if (currentColIndex > 0)
      {
        result.append(", ");
      }

      String value = this.getValueAsFormattedString(row, c);

      if (typedValues)
      {
        result.append(quoteJsonString(this.metaData.getColumnName(c)));
        result.append(": ");
        result.append(toTypedJsonValue(row.getValue(c), value));
        currentColIndex ++;
        continue;
      }

      boolean isNull = (value == null);
      if (isNull)
      {
        value = "null";
      }

      if (!isNull)
      {
        // Not only character columns can contain characters that must be escaped
        // (e.g. JSON, XML or array values are reported with a different type), so every value is escaped.
        value = StringUtil.escapeText(value, CharacterRange.RANGE_CONTROL, "");
        if (value.indexOf('"') > -1)
        {
          value = value.replace("\"", "\\\"");
        }
      }

      result.append(quoteJsonString(this.metaData.getColumnName(c)));
      result.append(": ");
      if (!isNull) result.append('"');
      result.append(value);
      if (!isNull) result.append('"');

      currentColIndex ++;
    }
    result.append("}");
    return result;
  }

}
