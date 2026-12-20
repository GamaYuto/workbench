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
import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;

import workbench.db.ColumnIdentifier;
import workbench.db.ConnectionMgr;
import workbench.db.WbConnection;

import workbench.storage.ResultInfo;
import workbench.storage.RowData;

import workbench.util.WbFile;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class MarkdownRowDataConverterTest
  extends WbTestCase
{
  public MarkdownRowDataConverterTest()
  {
    super("MarkdownRowDataConverterTest");
  }

  private ColumnIdentifier[] createColumns()
  {
    ColumnIdentifier id = new ColumnIdentifier("id", Types.INTEGER, true);
    id.setPosition(1);

    ColumnIdentifier name = new ColumnIdentifier("name", Types.VARCHAR);
    name.setPosition(2);

    ColumnIdentifier salary = new ColumnIdentifier("salary", Types.DECIMAL);
    salary.setPosition(3);

    return new ColumnIdentifier[] { id, name, salary };
  }

  private MarkdownRowDataConverter createConverter(ResultInfo info)
  {
    MarkdownRowDataConverter converter = new MarkdownRowDataConverter();
    converter.setResultInfo(info);
    return converter;
  }

  @Test
  public void testEscapeCell()
  {
    assertEquals("", MarkdownRowDataConverter.escapeCell(null));
    assertEquals("", MarkdownRowDataConverter.escapeCell(""));
    assertEquals("Arthur Dent", MarkdownRowDataConverter.escapeCell("Arthur Dent"));

    // pipes must be escaped, otherwise they would start a new cell
    assertEquals("a\\|b", MarkdownRowDataConverter.escapeCell("a|b"));
    assertEquals("\\|\\|", MarkdownRowDataConverter.escapeCell("||"));

    // a backslash in front of a pipe must be doubled, otherwise \\| would end the cell
    assertEquals("a\\\\\\|b", MarkdownRowDataConverter.escapeCell("a\\|b"));

    // other backslashes are not touched
    assertEquals("C:\\temp\\file", MarkdownRowDataConverter.escapeCell("C:\\temp\\file"));
    assertEquals("trailing\\", MarkdownRowDataConverter.escapeCell("trailing\\"));

    // a table row must be on a single line
    assertEquals("one<br>two", MarkdownRowDataConverter.escapeCell("one\ntwo"));
    assertEquals("one<br>two", MarkdownRowDataConverter.escapeCell("one\r\ntwo"));
    assertEquals("one<br>two", MarkdownRowDataConverter.escapeCell("one\rtwo"));
    assertEquals("one<br><br>two", MarkdownRowDataConverter.escapeCell("one\n\ntwo"));

    // other markdown characters are kept as they are
    assertEquals("snake_case *star* `code`", MarkdownRowDataConverter.escapeCell("snake_case *star* `code`"));
  }

  @Test
  public void testHeaderAndAlignment()
  {
    ResultInfo info = new ResultInfo(createColumns());
    MarkdownRowDataConverter converter = createConverter(info);

    String expected =
      "| id | name | salary |\n" +
      "| ---: | :--- | ---: |\n";
    assertEquals(expected, converter.getStart().toString());
    assertEquals("", converter.getEnd(0).toString());
  }

  @Test
  public void testConvertRows()
  {
    ResultInfo info = new ResultInfo(createColumns());
    MarkdownRowDataConverter converter = createConverter(info);

    RowData data = new RowData(info);
    data.setValue(0, 1);
    data.setValue(1, "Arthur");
    data.setValue(2, new BigDecimal("42.24"));

    String result = converter.getStart().toString();
    result += converter.convertRowData(data, 0).toString();

    data.setValue(0, 2);
    data.setValue(1, "Ford | Prefect");
    data.setValue(2, null);
    result += converter.convertRowData(data, 1).toString();

    data.setValue(0, 3);
    data.setValue(1, "first\nsecond");
    data.setValue(2, new BigDecimal("1"));
    result += converter.convertRowData(data, 2).toString();
    result += converter.getEnd(3).toString();

    String expected =
      "| id | name | salary |\n" +
      "| ---: | :--- | ---: |\n" +
      "| 1 | Arthur | 42.24 |\n" +
      "| 2 | Ford \\| Prefect |  |\n" +
      "| 3 | first<br>second | 1 |\n";
    assertEquals(expected, result);
  }

  @Test
  public void testNullString()
  {
    ResultInfo info = new ResultInfo(createColumns());
    MarkdownRowDataConverter converter = createConverter(info);
    converter.setNullString("(null)");

    RowData data = new RowData(info);
    data.setValue(0, 1);
    data.setValue(1, null);
    data.setValue(2, null);

    assertEquals("| 1 | (null) | (null) |\n", converter.convertRowData(data, 0).toString());
  }

  @Test
  public void testHeaderIsEscaped()
  {
    ColumnIdentifier col = new ColumnIdentifier("a|b", Types.VARCHAR);
    col.setPosition(1);
    ResultInfo info = new ResultInfo(new ColumnIdentifier[] { col });
    MarkdownRowDataConverter converter = createConverter(info);

    String expected =
      "| a\\|b |\n" +
      "| :--- |\n";
    assertEquals(expected, converter.getStart().toString());
  }

  @Test
  public void testColumnSelection()
  {
    ColumnIdentifier[] columns = createColumns();
    ResultInfo info = new ResultInfo(columns);
    MarkdownRowDataConverter converter = createConverter(info);
    converter.setColumnsToExport(List.of(columns[0], columns[2]));

    RowData data = new RowData(info);
    data.setValue(0, 1);
    data.setValue(1, "Arthur");
    data.setValue(2, new BigDecimal("42.24"));

    String expected =
      "| id | salary |\n" +
      "| ---: | ---: |\n";
    assertEquals(expected, converter.getStart().toString());
    assertEquals("| 1 | 42.24 |\n", converter.convertRowData(data, 0).toString());
  }

  @Test
  public void testLineEnding()
  {
    ResultInfo info = new ResultInfo(createColumns());
    MarkdownRowDataConverter converter = createConverter(info);
    converter.setLineEnding("\r\n");

    RowData data = new RowData(info);
    data.setValue(0, 1);
    data.setValue(1, "Arthur");
    data.setValue(2, new BigDecimal("1"));

    String expected =
      "| id | name | salary |\r\n" +
      "| ---: | :--- | ---: |\r\n";
    assertEquals(expected, converter.getStart().toString());
    assertEquals("| 1 | Arthur | 1 |\r\n", converter.convertRowData(data, 0).toString());
  }

  @Test
  public void testExportType()
  {
    assertEquals(ExportType.MARKDOWN, ExportType.getExportType("markdown"));
    assertEquals(ExportType.MARKDOWN, ExportType.getExportType("MARKDOWN"));
    assertEquals(ExportType.MARKDOWN, ExportType.getExportType("md"));
    assertEquals(".md", ExportType.MARKDOWN.getDefaultFileExtension());
    assertEquals("12", ExportType.MARKDOWN.getCode());
    assertEquals(ExportType.MARKDOWN, ExportType.getTypeFromCode("12"));
    assertFalse(ExportType.MARKDOWN.isSqlType());
  }

  @Test
  public void testExportQueryResult()
    throws Exception
  {
    TestUtil util = new TestUtil("MarkdownExportTest");
    util.emptyBaseDirectory();
    try
    {
      WbConnection con = util.getConnection();

      String script =
        "CREATE TABLE person (nr integer, firstname varchar(20), lastname varchar(30));\n" +
        "INSERT INTO person (nr, firstname, lastname) VALUES (1, 'Arthur', 'Dent');\n" +
        "INSERT INTO person (nr, firstname, lastname) VALUES (2, 'Ford', 'Pre|fect');\n" +
        "INSERT INTO person (nr, firstname, lastname) VALUES (3, 'Tricia', null);\n" +
        "commit;\n";
      TestUtil.executeScript(con, script);

      DataExporter exporter = new DataExporter(con);
      exporter.setOutputType(ExportType.MARKDOWN);
      assertTrue(exporter.getExportType() == ExportType.MARKDOWN);

      WbFile exportFile = new WbFile(util.getBaseDir(), "person.md");
      exporter.addQueryJob("SELECT nr, firstname, lastname FROM person ORDER BY nr", exportFile, null);

      long rowCount = exporter.startExport();
      assertEquals(3, rowCount);

      List<String> lines = TestUtil.readLines(exportFile);
      assertEquals(5, lines.size());
      assertEquals("| NR | FIRSTNAME | LASTNAME |", lines.get(0));
      assertEquals("| ---: | :--- | :--- |", lines.get(1));
      assertEquals("| 1 | Arthur | Dent |", lines.get(2));
      assertEquals("| 2 | Ford | Pre\\|fect |", lines.get(3));
      assertEquals("| 3 | Tricia |  |", lines.get(4));
    }
    finally
    {
      ConnectionMgr.getInstance().disconnectAll();
    }
  }
}
