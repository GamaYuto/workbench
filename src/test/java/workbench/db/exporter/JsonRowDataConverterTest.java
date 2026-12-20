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

import java.math.BigDecimal;
import java.sql.Types;
import java.time.LocalDateTime;

import workbench.db.ColumnIdentifier;
import workbench.db.TableIdentifier;

import workbench.storage.ResultInfo;
import workbench.storage.RowData;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;;

public class JsonRowDataConverterTest
{

  @Test
  public void testConvertDataNoResultName()
  {
    ColumnIdentifier id = new ColumnIdentifier("id", Types.INTEGER, true);
    id.setPosition(1);

    ColumnIdentifier fname = new ColumnIdentifier("firstname", Types.VARCHAR);
    fname.setPosition(2);

    ColumnIdentifier lname = new ColumnIdentifier("lastname", Types.VARCHAR);
    lname.setPosition(3);

    ResultInfo info = new ResultInfo(new ColumnIdentifier[] {id, fname, lname});
    JsonRowDataConverter converter = new JsonRowDataConverter();
    converter.setResultInfo(info);
    converter.setUseResultName(false);

    RowData data = new RowData(info);
    data.setValue(0, 1);
    data.setValue(1, "Arthur");
    data.setValue(2, "Dent");

    String result = converter.getStart().toString();
    result += converter.convertRowData(data, 0).toString();

    data.setValue(0, 2);
    data.setValue(1, "Ford");
    data.setValue(2, "Prefect");
    result += converter.convertRowData(data, 1).toString();
    result += converter.getEnd(2).toString();
    String expected =
      "[\n" +
      "  {\"id\": \"1\", \"firstname\": \"Arthur\", \"lastname\": \"Dent\"},\n" +
      "  {\"id\": \"2\", \"firstname\": \"Ford\", \"lastname\": \"Prefect\"}\n" +
      "]";
    assertEquals(expected, result);
  }

  @Test
  public void testConvertRowData()
    throws Exception
  {
    ColumnIdentifier id = new ColumnIdentifier("id", Types.INTEGER, true);
    id.setPosition(1);

    ColumnIdentifier fname = new ColumnIdentifier("firstname", Types.VARCHAR);
    fname.setPosition(2);

    ColumnIdentifier lname = new ColumnIdentifier("lastname", Types.VARCHAR);
    lname.setPosition(3);

    ColumnIdentifier lastLogin = new ColumnIdentifier("last_login", Types.TIMESTAMP);
    lname.setPosition(4);

    ColumnIdentifier salaray = new ColumnIdentifier("salary", Types.DECIMAL);
    salaray.setPosition(5);

    ResultInfo info = new ResultInfo(new ColumnIdentifier[] { id, fname, lname, lastLogin, salaray });
    info.setUpdateTable(new TableIdentifier("PERSON"));
    JsonRowDataConverter converter = new JsonRowDataConverter();
    converter.setResultInfo(info);
    converter.setUseResultName(true);

    LocalDateTime login = LocalDateTime.of(2013,1,12,14,56,12,000);

    RowData data = new RowData(info);
    data.setValue(0, 1);
    data.setValue(1, "Arthur");
    data.setValue(2, "Dent");
    data.setValue(3, java.sql.Timestamp.valueOf(login));
    data.setValue(4, new BigDecimal("42.24"));

    String result = converter.getStart().toString();
    result += converter.convertRowData(data, 0).toString();

    data.setValue(0, 2);
    data.setValue(1, "Ford");
    data.setValue(2, "\"Prefect\"");
    data.setValue(3, null);
    data.setValue(4, new BigDecimal("24.42"));

    result += converter.convertRowData(data, 1).toString();
    result += converter.getEnd(2).toString();

    String expected =
      "{\n" +
      "  \"person\":\n" +
      "  [\n" +
      "    {\"id\": \"1\", \"firstname\": \"Arthur\", \"lastname\": \"Dent\", \"last_login\": \"2013-01-12 14:56:12.000\", \"salary\": \"42.24\"},\n" +
      "    {\"id\": \"2\", \"firstname\": \"Ford\", \"lastname\": \"\\\"Prefect\\\"\", \"last_login\": null, \"salary\": \"24.42\"}\n" +
      "  ]\n" +
      "}";
    assertEquals(expected, result);
  }

  @Test
  public void testTypedValues()
  {
    ColumnIdentifier id = new ColumnIdentifier("id", Types.INTEGER, true);
    ColumnIdentifier active = new ColumnIdentifier("active", Types.BOOLEAN);
    ColumnIdentifier price = new ColumnIdentifier("price", Types.DECIMAL);
    ColumnIdentifier ratio = new ColumnIdentifier("ratio", Types.DOUBLE);
    ColumnIdentifier name = new ColumnIdentifier("name", Types.VARCHAR);
    ColumnIdentifier created = new ColumnIdentifier("created", Types.DATE);

    ResultInfo info = new ResultInfo(new ColumnIdentifier[] { id, active, price, ratio, name, created });
    JsonRowDataConverter converter = new JsonRowDataConverter();
    converter.setResultInfo(info);
    converter.setUseResultName(false);
    converter.setTypedValues(true);

    RowData data = new RowData(info);
    data.setValue(0, 1);
    data.setValue(1, Boolean.TRUE);
    data.setValue(2, new BigDecimal("10.50"));
    data.setValue(3, 1.5d);
    data.setValue(4, "Ford \"Prefect\" c:\\temp\nline2\ttab");
    data.setValue(5, java.sql.Date.valueOf("2024-01-05"));

    String result = converter.getStart().toString();
    result += converter.convertRowData(data, 0).toString();

    data.setValue(0, 2);
    data.setValue(1, Boolean.FALSE);
    data.setValue(2, null);
    data.setValue(3, Double.NaN);
    data.setValue(4, null);
    data.setValue(5, null);
    result += converter.convertRowData(data, 1).toString();
    result += converter.getEnd(2).toString();

    String expected =
      "[\n" +
      "  {\"id\": 1, \"active\": true, \"price\": 10.50, \"ratio\": 1.5, " +
        "\"name\": \"Ford \\\"Prefect\\\" c:\\\\temp\\nline2\\ttab\", \"created\": \"2024-01-05\"},\n" +
      "  {\"id\": 2, \"active\": false, \"price\": null, \"ratio\": \"NaN\", \"name\": null, \"created\": null}\n" +
      "]";
    assertEquals(expected, result);
  }

  @Test
  public void testDefaultModeEscapesAllTypes()
  {
    // json/jsonb columns are reported as Types.OTHER, they must be escaped as well
    ColumnIdentifier doc = new ColumnIdentifier("doc \"x\"", Types.OTHER);
    ColumnIdentifier num = new ColumnIdentifier("num", Types.INTEGER);
    ColumnIdentifier txt = new ColumnIdentifier("txt", Types.VARCHAR);

    ResultInfo info = new ResultInfo(new ColumnIdentifier[] { doc, num, txt });
    JsonRowDataConverter converter = new JsonRowDataConverter();
    converter.setResultInfo(info);
    converter.setUseResultName(false);

    RowData data = new RowData(info);
    data.setValue(0, "{\"a\": 1, \"b\": \"x\\y\"}");
    data.setValue(1, 42);
    data.setValue(2, "c:\\temp \"q\"");

    String result = converter.getStart().toString();
    result += converter.convertRowData(data, 0).toString();
    result += converter.getEnd(1).toString();

    String expected =
      "[\n" +
      "  {\"doc \\\"x\\\"\": \"{\\\"a\\\": 1, \\\"b\\\": \\\"x\\\\y\\\"}\", \"num\": \"42\", \"txt\": \"c:\\\\temp \\\"q\\\"\"}\n" +
      "]";
    assertEquals(expected, result);
  }

  @Test
  public void testQuoteJsonString()
  {
    assertEquals("null", JsonRowDataConverter.quoteJsonString(null));
    assertEquals("\"\"", JsonRowDataConverter.quoteJsonString(""));
    assertEquals("\"abc\"", JsonRowDataConverter.quoteJsonString("abc"));
    assertEquals("\"a\\\"b\"", JsonRowDataConverter.quoteJsonString("a\"b"));
    assertEquals("\"a\\\\b\"", JsonRowDataConverter.quoteJsonString("a\\b"));
    assertEquals("\"\\n\\r\\t\\b\\f\"", JsonRowDataConverter.quoteJsonString("\n\r\t\b\f"));
    assertEquals("\"\\u0001\\u001f\"", JsonRowDataConverter.quoteJsonString("\u0001\u001f"));
    // non-ASCII characters are valid in JSON and are left as they are
    assertEquals("\"\u00f1and\u00fa\"", JsonRowDataConverter.quoteJsonString("\u00f1and\u00fa"));
  }

  @Test
  public void testToTypedJsonValue()
  {
    assertEquals("null", JsonRowDataConverter.toTypedJsonValue(null, null));
    assertEquals("true", JsonRowDataConverter.toTypedJsonValue(Boolean.TRUE, "true"));
    assertEquals("false", JsonRowDataConverter.toTypedJsonValue(Boolean.FALSE, "false"));
    assertEquals("42", JsonRowDataConverter.toTypedJsonValue(42, "42"));
    assertEquals("-0.5", JsonRowDataConverter.toTypedJsonValue(-0.5d, "-0.5"));
    assertEquals("1.0E10", JsonRowDataConverter.toTypedJsonValue(1.0E10d, "1.0E10"));
    // Not valid JSON numbers
    assertEquals("\"NaN\"", JsonRowDataConverter.toTypedJsonValue(Double.NaN, "NaN"));
    assertEquals("\"Infinity\"", JsonRowDataConverter.toTypedJsonValue(Double.POSITIVE_INFINITY, "Infinity"));
    // text that looks like a number stays a string
    assertEquals("\"42\"", JsonRowDataConverter.toTypedJsonValue("42", "42"));
    assertEquals("\"007\"", JsonRowDataConverter.toTypedJsonValue("007", "007"));
  }

}
