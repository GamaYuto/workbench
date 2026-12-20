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

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.resource.Settings;

import workbench.db.ConnectionMgr;
import workbench.db.WbConnection;

import workbench.util.WbFile;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ParquetRowDataConverterTest
  extends WbTestCase
{
  public ParquetRowDataConverterTest()
  {
    super("ParquetRowDataConverterTest");
  }

  @AfterEach
  public void tearDown()
    throws Exception
  {
    ConnectionMgr.getInstance().disconnectAll();
    Settings.getInstance().setProperty(ParquetExportWriter.PROP_COMPRESSION, null);
  }

  private int countTempDirs()
  {
    File[] dirs = new File(System.getProperty("java.io.tmpdir")).listFiles((dir, name) -> name.startsWith("wb-parquet-"));
    return dirs == null ? 0 : dirs.length;
  }

  /**
   * Runs a query with DuckDB (which is used to verify the generated file).
   */
  private List<List<String>> query(String sql)
    throws Exception
  {
    List<List<String>> result = new ArrayList<>();
    try (Connection con = DriverManager.getConnection("jdbc:duckdb:");
         Statement stmt = con.createStatement();
         ResultSet rs = stmt.executeQuery(sql))
    {
      int cols = rs.getMetaData().getColumnCount();
      while (rs.next())
      {
        List<String> row = new ArrayList<>();
        for (int i=1; i <= cols; i++)
        {
          row.add(rs.getString(i));
        }
        result.add(row);
      }
    }
    return result;
  }

  private String path(File f)
  {
    return f.getAbsolutePath().replace("'", "''");
  }

  @Test
  public void testTypeMapping()
  {
    assertEquals("INTEGER", ParquetRowDataConverter.getDuckDbType(Types.INTEGER, 10, 0));
    assertEquals("BIGINT", ParquetRowDataConverter.getDuckDbType(Types.BIGINT, 19, 0));
    assertEquals("SMALLINT", ParquetRowDataConverter.getDuckDbType(Types.SMALLINT, 5, 0));
    assertEquals("BOOLEAN", ParquetRowDataConverter.getDuckDbType(Types.BOOLEAN, 1, 0));
    assertEquals("BOOLEAN", ParquetRowDataConverter.getDuckDbType(Types.BIT, 1, 0));
    assertEquals("DOUBLE", ParquetRowDataConverter.getDuckDbType(Types.DOUBLE, 17, 0));
    assertEquals("DOUBLE", ParquetRowDataConverter.getDuckDbType(Types.FLOAT, 17, 0));
    assertEquals("FLOAT", ParquetRowDataConverter.getDuckDbType(Types.REAL, 7, 0));
    assertEquals("DECIMAL(10,2)", ParquetRowDataConverter.getDuckDbType(Types.DECIMAL, 10, 2));
    assertEquals("DECIMAL(38,0)", ParquetRowDataConverter.getDuckDbType(Types.NUMERIC, 38, 0));
    // not supported by DuckDB or not defined
    assertEquals("DOUBLE", ParquetRowDataConverter.getDuckDbType(Types.NUMERIC, 50, 2));
    assertEquals("DOUBLE", ParquetRowDataConverter.getDuckDbType(Types.NUMERIC, 0, 0));
    assertEquals("DOUBLE", ParquetRowDataConverter.getDuckDbType(Types.NUMERIC, 38, -127));
    assertEquals("DATE", ParquetRowDataConverter.getDuckDbType(Types.DATE, 10, 0));
    assertEquals("TIMESTAMP", ParquetRowDataConverter.getDuckDbType(Types.TIMESTAMP, 26, 0));
    assertEquals("TIMESTAMPTZ", ParquetRowDataConverter.getDuckDbType(Types.TIMESTAMP_WITH_TIMEZONE, 26, 0));
    assertEquals("TIME", ParquetRowDataConverter.getDuckDbType(Types.TIME, 8, 0));
    assertEquals("BLOB", ParquetRowDataConverter.getDuckDbType(Types.VARBINARY, 100, 0));
    assertEquals("BLOB", ParquetRowDataConverter.getDuckDbType(Types.BLOB, 100, 0));
    assertEquals("VARCHAR", ParquetRowDataConverter.getDuckDbType(Types.VARCHAR, 100, 0));
    assertEquals("VARCHAR", ParquetRowDataConverter.getDuckDbType(Types.CLOB, 100, 0));
    assertEquals("VARCHAR", ParquetRowDataConverter.getDuckDbType(Types.OTHER, 0, 0));
  }

  @Test
  public void testParsePrecision()
  {
    assertArrayEquals(new int[] {10, 2}, ParquetRowDataConverter.parsePrecisionAndScale("DECIMAL(10,2)"));
    assertArrayEquals(new int[] {10, 2}, ParquetRowDataConverter.parsePrecisionAndScale("NUMERIC( 10 , 2 )"));
    assertArrayEquals(new int[] {5, 0}, ParquetRowDataConverter.parsePrecisionAndScale("NUMBER(5)"));
    assertArrayEquals(new int[] {38, -127}, ParquetRowDataConverter.parsePrecisionAndScale("NUMBER(38,-127)"));
    assertNull(ParquetRowDataConverter.parsePrecisionAndScale("NUMERIC"));
    assertNull(ParquetRowDataConverter.parsePrecisionAndScale(null));
  }

  @Test
  public void testCompressionOption()
  {
    ParquetRowDataConverter conv = new ParquetRowDataConverter();
    assertEquals("snappy", conv.getCompression());
    conv.setCompression("ZSTD");
    assertEquals("zstd", conv.getCompression());
    conv.setCompression("gzip");
    assertEquals("gzip", conv.getCompression());
    // anything that is not supported by DuckDB must not end up in the COPY statement
    conv.setCompression("snappy); DROP TABLE x; --");
    assertEquals("snappy", conv.getCompression());
    conv.setCompression(null);
    assertEquals("snappy", conv.getCompression());
  }

  @Test
  public void testExportType()
  {
    assertEquals(ExportType.PARQUET, ExportType.getExportType("parquet"));
    assertEquals(ExportType.PARQUET, ExportType.getExportType("PARQUET"));
    assertEquals(".parquet", ExportType.PARQUET.getDefaultFileExtension());
    assertEquals("13", ExportType.PARQUET.getCode());
    assertEquals(ExportType.PARQUET, ExportType.getTypeFromCode("13"));
    assertFalse(ExportType.PARQUET.isSqlType());
    assertTrue(ParquetRowDataConverter.isDriverAvailable());
  }

  @Test
  public void testExportTable()
    throws Exception
  {
    TestUtil util = new TestUtil("ParquetExportTest");
    util.emptyBaseDirectory();
    int tempDirs = countTempDirs();
    WbConnection con = util.getConnection();

    String script =
      "CREATE TABLE data (id integer not null primary key, name varchar(50), amount decimal(10,2), ratio double, " +
      "  created date, changed timestamp, active boolean, bin varbinary(10), big bigint);\n" +
      "INSERT INTO data VALUES (1, 'Arthur', 42.50, 1.5, '2024-02-29', '2024-02-29 13:14:15', true, X'0102FF', 9000000000);\n" +
      "INSERT INTO data VALUES (2, 'Ford ''Prefect'' | \u00e4\u00f6\u00fc \u20ac', -0.01, null, null, null, false, null, null);\n" +
      "INSERT INTO data VALUES (3, null, null, 0, '1999-12-31', '1999-12-31 23:59:59', null, X'', -1);\n" +
      "commit;\n";
    TestUtil.executeScript(con, script);

    DataExporter exporter = new DataExporter(con);
    exporter.setOutputType(ExportType.PARQUET);
    assertEquals(ExportType.PARQUET, exporter.getExportType());

    // the apostrophe makes sure that the file name is correctly escaped in the generated SQL
    WbFile exportFile = new WbFile(util.getBaseDir(), "o'brien data.parquet");
    exporter.addQueryJob("SELECT * FROM data ORDER BY id", exportFile, null);
    long rowCount = exporter.startExport();
    assertEquals(3, rowCount);
    assertEquals(0, exporter.getErrors().length(), exporter.getErrors().toString());
    assertTrue(exportFile.exists());
    assertTrue(exportFile.length() > 0);

    // a Parquet file starts and ends with the magic number "PAR1"
    byte[] content = java.nio.file.Files.readAllBytes(exportFile.toPath());
    assertEquals("PAR1", new String(content, 0, 4, java.nio.charset.StandardCharsets.US_ASCII));
    assertEquals("PAR1", new String(content, content.length - 4, 4, java.nio.charset.StandardCharsets.US_ASCII));

    String file = path(exportFile);

    List<List<String>> types = query("SELECT column_name, column_type FROM (DESCRIBE SELECT * FROM read_parquet('" + file + "'))");
    assertEquals(9, types.size());
    assertEquals(List.of("ID", "INTEGER"), types.get(0));
    assertEquals(List.of("NAME", "VARCHAR"), types.get(1));
    assertEquals(List.of("AMOUNT", "DECIMAL(10,2)"), types.get(2));
    assertEquals(List.of("RATIO", "DOUBLE"), types.get(3));
    assertEquals(List.of("CREATED", "DATE"), types.get(4));
    assertEquals(List.of("CHANGED", "TIMESTAMP"), types.get(5));
    assertEquals(List.of("ACTIVE", "BOOLEAN"), types.get(6));
    assertEquals(List.of("BIN", "BLOB"), types.get(7));
    assertEquals(List.of("BIG", "BIGINT"), types.get(8));

    List<List<String>> rows = query(
      "SELECT id, name, amount, ratio, created, changed, active, hex(bin), big FROM read_parquet('" + file + "') ORDER BY id");
    assertEquals(3, rows.size());

    List<String> first = rows.get(0);
    assertEquals("1", first.get(0));
    assertEquals("Arthur", first.get(1));
    assertEquals("42.50", first.get(2));
    assertEquals("1.5", first.get(3));
    assertEquals("2024-02-29", first.get(4));
    assertTrue(first.get(5).startsWith("2024-02-29 13:14:15"), first.get(5));
    assertEquals("true", first.get(6));
    assertEquals("0102FF", first.get(7));
    assertEquals("9000000000", first.get(8));

    List<String> second = rows.get(1);
    assertEquals("Ford 'Prefect' | \u00e4\u00f6\u00fc \u20ac", second.get(1));
    assertEquals("-0.01", second.get(2));
    assertNull(second.get(3));
    assertNull(second.get(4));
    assertNull(second.get(5));
    assertEquals("false", second.get(6));
    assertNull(second.get(7));
    assertNull(second.get(8));

    List<String> third = rows.get(2);
    assertNull(third.get(1));
    assertNull(third.get(2));
    assertEquals("0.0", third.get(3));
    assertEquals("1999-12-31", third.get(4));
    assertNull(third.get(6));
    assertEquals("", third.get(7));
    assertEquals("-1", third.get(8));

    // the temporary DuckDB database must have been removed
    assertEquals(tempDirs, countTempDirs());
  }

  @Test
  public void testDuplicateColumnNamesAndCompression()
    throws Exception
  {
    TestUtil util = new TestUtil("ParquetExportDuplicates");
    util.emptyBaseDirectory();
    WbConnection con = util.getConnection();
    TestUtil.executeScript(con,
      "CREATE TABLE a (id integer, val varchar(10));\n" +
      "CREATE TABLE b (id integer, val varchar(10));\n" +
      "INSERT INTO a VALUES (1, 'a1');\n" +
      "INSERT INTO b VALUES (1, 'b1');\n" +
      "commit;\n");

    Settings.getInstance().setProperty(ParquetExportWriter.PROP_COMPRESSION, "zstd");

    DataExporter exporter = new DataExporter(con);
    exporter.setOutputType(ExportType.PARQUET);
    WbFile exportFile = new WbFile(util.getBaseDir(), "joined.parquet");
    exporter.addQueryJob("SELECT a.id, b.id, a.val, b.val FROM a JOIN b ON a.id = b.id", exportFile, null);
    assertEquals(1, exporter.startExport());

    String file = path(exportFile);
    List<List<String>> names = query("SELECT column_name FROM (DESCRIBE SELECT * FROM read_parquet('" + file + "'))");
    assertEquals(4, names.size());
    assertEquals("ID", names.get(0).get(0));
    assertEquals("ID_2", names.get(1).get(0));
    assertEquals("VAL", names.get(2).get(0));
    assertEquals("VAL_2", names.get(3).get(0));

    List<List<String>> codec = query("SELECT DISTINCT compression FROM parquet_metadata('" + file + "')");
    assertEquals(1, codec.size());
    assertEquals("ZSTD", codec.get(0).get(0).toUpperCase());

    List<List<String>> rows = query("SELECT * FROM read_parquet('" + file + "')");
    assertEquals(List.of("1", "1", "a1", "b1"), rows.get(0));
  }

  @Test
  public void testManyRows()
    throws Exception
  {
    TestUtil util = new TestUtil("ParquetExportMany");
    util.emptyBaseDirectory();
    WbConnection con = util.getConnection();
    TestUtil.executeScript(con, "CREATE TABLE numbers (n integer, txt varchar(20));\ncommit;\n");
    try (java.sql.PreparedStatement pstmt = con.getSqlConnection().prepareStatement("INSERT INTO numbers VALUES (?, ?)"))
    {
      for (int i=1; i <= 2500; i++)
      {
        pstmt.setInt(1, i);
        pstmt.setString(2, "row " + i);
        pstmt.addBatch();
      }
      pstmt.executeBatch();
    }
    con.commit();

    DataExporter exporter = new DataExporter(con);
    exporter.setOutputType(ExportType.PARQUET);
    WbFile exportFile = new WbFile(util.getBaseDir(), "numbers.parquet");
    exporter.addQueryJob("SELECT * FROM numbers", exportFile, null);
    // more rows than one batch of the converter
    assertEquals(2500, exporter.startExport());

    List<List<String>> rows = query("SELECT count(*), sum(n), min(txt), max(n) FROM read_parquet('" + path(exportFile) + "')");
    assertEquals(List.of("2500", "3126250", "row 1", "2500"), rows.get(0));
  }
}
