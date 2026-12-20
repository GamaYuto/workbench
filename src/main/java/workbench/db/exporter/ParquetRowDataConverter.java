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
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;
import workbench.resource.ResourceMgr;

import workbench.db.ColumnIdentifier;
import workbench.db.ConnectionMgr;
import workbench.db.DbDriver;
import workbench.db.JdbcUtils;

import workbench.storage.RowData;

import workbench.util.FileUtil;
import workbench.util.SqlUtil;
import workbench.util.StringUtil;

/**
 * Creates an Apache Parquet file.
 *
 * Writing Parquet files with the reference implementation would require Hadoop and a lot of other libraries
 * (about 75-90MB). Therefore the file is written by DuckDB, which can write Parquet natively:
 * the rows are inserted into a temporary DuckDB database (which is a file in the temp directory, so
 * large exports are not limited by the memory) and at the end of the export the table is written
 * to the target file using <tt>COPY ... TO ... (FORMAT PARQUET)</tt>.
 *
 * This requires the DuckDB JDBC driver (either in the classpath or registered as a driver).
 *
 * @see ParquetExportWriter
 */
public class ParquetRowDataConverter
  extends RowDataConverter
{
  public static final String DUCKDB_DRIVER = "org.duckdb.DuckDBDriver";
  public static final String DEFAULT_COMPRESSION = "snappy";
  private static final List<String> COMPRESSIONS = List.of("snappy", "zstd", "gzip", "lz4_raw", "uncompressed");

  private static final Pattern PRECISION = Pattern.compile("\\(\\s*(\\d+)\\s*(?:,\\s*(-?\\d+)\\s*)?\\)");
  private static final String TABLE_NAME = "wb_parquet_export";
  private static final int BATCH_SIZE = 1000;

  private String compression = DEFAULT_COMPRESSION;

  private Connection duckDb;
  private PreparedStatement insert;
  private File tempDir;
  private int pendingRows;
  private int[] columnIndexes;
  private String[] duckTypes;

  public void setCompression(String name)
  {
    if (name != null && COMPRESSIONS.contains(name.trim().toLowerCase(Locale.ROOT)))
    {
      this.compression = name.trim().toLowerCase(Locale.ROOT);
    }
    else
    {
      this.compression = DEFAULT_COMPRESSION;
    }
  }

  public String getCompression()
  {
    return compression;
  }

  /**
   * Checks if the DuckDB JDBC driver that is needed to write Parquet files is available.
   */
  public static boolean isDriverAvailable()
  {
    try
    {
      Class.forName(DUCKDB_DRIVER);
      return true;
    }
    catch (Throwable th)
    {
      // not in the classpath, maybe it is a registered driver (with an external jar file)
    }

    try
    {
      DbDriver drv = ConnectionMgr.getInstance().findRegisteredDriver(DUCKDB_DRIVER);
      return drv != null;
    }
    catch (Throwable th)
    {
      return false;
    }
  }

  @Override
  public StringBuilder getStart()
  {
    closeDuckDb();

    File target = getOutputFile();
    if (target == null)
    {
      throw new IllegalStateException("No output file defined");
    }

    try
    {
      tempDir = Files.createTempDirectory("wb-parquet-").toFile();
      duckDb = connect(new File(tempDir, "export.duckdb"));

      List<String> names = new ArrayList<>();
      List<Integer> indexes = new ArrayList<>();
      StringBuilder create = new StringBuilder(200);
      create.append("CREATE TABLE ").append(TABLE_NAME).append(" (");
      Set<String> used = new HashSet<>();
      for (int c=0; c < metaData.getColumnCount(); c++)
      {
        if (!includeColumnInExport(c)) continue;

        String name = SqlUtil.removeObjectQuotes(metaData.getColumnDisplayName(c));
        names.add(createUniqueName(name, c, used));
        indexes.add(c);
      }

      if (indexes.isEmpty())
      {
        throw new IllegalStateException("No columns to export");
      }

      columnIndexes = new int[indexes.size()];
      duckTypes = new String[indexes.size()];
      StringBuilder placeholders = new StringBuilder(indexes.size() * 2);
      for (int i=0; i < indexes.size(); i++)
      {
        int col = indexes.get(i);
        columnIndexes[i] = col;
        duckTypes[i] = getDuckDbType(metaData.getColumn(col));
        if (i > 0)
        {
          create.append(", ");
          placeholders.append(',');
        }
        create.append(quote(names.get(i))).append(' ');
        create.append(duckTypes[i]);
        placeholders.append('?');
      }
      create.append(')');

      try (Statement stmt = duckDb.createStatement())
      {
        stmt.execute(create.toString());
      }
      insert = duckDb.prepareStatement("INSERT INTO " + TABLE_NAME + " VALUES (" + placeholders + ")");
      pendingRows = 0;
    }
    catch (Exception ex)
    {
      closeDuckDb();
      throw wrap(ex);
    }
    return new StringBuilder(0);
  }

  @Override
  public StringBuilder convertRowData(RowData row, long rowIndex)
  {
    try
    {
      for (int i=0; i < columnIndexes.length; i++)
      {
        bind(i + 1, duckTypes[i], row.getValue(columnIndexes[i]));
      }
      insert.addBatch();
      pendingRows++;
      if (pendingRows >= BATCH_SIZE)
      {
        flush();
      }
    }
    catch (Exception ex)
    {
      closeDuckDb();
      throw wrap(ex);
    }
    return new StringBuilder(0);
  }

  @Override
  public StringBuilder getEnd(long totalRows)
  {
    if (duckDb == null) return new StringBuilder(0);

    try
    {
      flush();
      File target = getOutputFile();
      String sql = "COPY " + TABLE_NAME + " TO '" + target.getAbsolutePath().replace("'", "''") + "' (FORMAT PARQUET, COMPRESSION " + compression + ")";
      try (Statement stmt = duckDb.createStatement())
      {
        stmt.execute(sql);
      }
    }
    catch (Exception ex)
    {
      throw wrap(ex);
    }
    finally
    {
      closeDuckDb();
    }
    return new StringBuilder(0);
  }

  @Override
  public void exportFinished()
    throws IOException
  {
    // also cleans up if the export was cancelled or failed
    closeDuckDb();
    super.exportFinished();
  }

  private void flush()
    throws SQLException
  {
    if (pendingRows > 0 && insert != null)
    {
      insert.executeBatch();
      pendingRows = 0;
    }
  }

  private Connection connect(File dbFile)
    throws SQLException
  {
    try
    {
      DbDriver driver = ConnectionMgr.getInstance().findDriver(DUCKDB_DRIVER);
      return driver.connect("jdbc:duckdb:" + dbFile.getAbsolutePath(), null, null, "SQL Workbench/J Parquet export", null);
    }
    catch (ClassNotFoundException | NoClassDefFoundError cnf)
    {
      throw new SQLException(ResourceMgr.getString("ErrNoParquet"), cnf);
    }
    catch (SQLException sql)
    {
      throw sql;
    }
    catch (Exception ex)
    {
      throw new SQLException(ResourceMgr.getString("ErrNoParquet") + " (" + ex.getMessage() + ")", ex);
    }
  }

  private void closeDuckDb()
  {
    JdbcUtils.closeStatement(insert);
    insert = null;
    if (duckDb != null)
    {
      try
      {
        duckDb.close();
      }
      catch (Exception ex)
      {
        LogMgr.logWarning(new CallerInfo(){}, "Could not close the temporary DuckDB connection", ex);
      }
      duckDb = null;
    }

    if (tempDir != null)
    {
      File[] files = tempDir.listFiles();
      if (files != null)
      {
        for (File f : files)
        {
          if (!f.delete()) f.deleteOnExit();
        }
      }
      if (!tempDir.delete()) tempDir.deleteOnExit();
      tempDir = null;
    }
    pendingRows = 0;
  }

  private IllegalStateException wrap(Exception ex)
  {
    if (ex instanceof IllegalStateException ise) return ise;
    String msg = ex.getMessage();
    return new IllegalStateException(StringUtil.isBlank(msg) ? ex.getClass().getSimpleName() : msg, ex);
  }

  private static String quote(String name)
  {
    return '"' + name.replace("\"", "\"\"") + '"';
  }

  private static String createUniqueName(String name, int column, Set<String> used)
  {
    String base = StringUtil.isBlank(name) ? "column_" + (column + 1) : name;
    String result = base;
    int counter = 2;
    while (!used.add(result.toLowerCase(Locale.ROOT)))
    {
      result = base + "_" + counter;
      counter++;
    }
    return result;
  }

  /**
   * Returns the DuckDB data type that is used to store the given column.
   *
   * The precision of numeric columns is taken from the DBMS type, as the "size" of a column
   * is the display size for most data types.
   */
  static String getDuckDbType(ColumnIdentifier col)
  {
    int size = col.getColumnSize();
    int digits = col.getDecimalDigits();
    if (col.getDataType() == Types.NUMERIC || col.getDataType() == Types.DECIMAL)
    {
      int[] def = parsePrecisionAndScale(col.getDbmsType());
      if (def == null)
      {
        size = 0;
      }
      else
      {
        size = def[0];
        digits = def[1];
      }
    }
    return getDuckDbType(col.getDataType(), size, digits);
  }

  /**
   * Extracts the precision and scale from a type definition such as <tt>NUMERIC(10,2)</tt> or <tt>DECIMAL(5)</tt>.
   *
   * @return an array with the precision and the scale, or null if the type has no precision
   */
  static int[] parsePrecisionAndScale(String dbmsType)
  {
    if (dbmsType == null) return null;
    Matcher m = PRECISION.matcher(dbmsType);
    if (!m.find()) return null;
    try
    {
      int precision = Integer.parseInt(m.group(1));
      int scale = m.group(2) == null ? 0 : Integer.parseInt(m.group(2));
      return new int[] {precision, scale};
    }
    catch (NumberFormatException nfe)
    {
      return null;
    }
  }

  /**
   * Returns the DuckDB data type that is used to store a column with the given JDBC type.
   *
   * Types that have no direct counterpart are stored as text.
   */
  public static String getDuckDbType(int jdbcType, int size, int digits)
  {
    switch (jdbcType)
    {
      case Types.BIT:
      case Types.BOOLEAN:
        return "BOOLEAN";
      case Types.TINYINT:
        return "TINYINT";
      case Types.SMALLINT:
        return "SMALLINT";
      case Types.INTEGER:
        return "INTEGER";
      case Types.BIGINT:
        return "BIGINT";
      case Types.REAL:
        return "FLOAT";
      case Types.FLOAT:
      case Types.DOUBLE:
        return "DOUBLE";
      case Types.NUMERIC:
      case Types.DECIMAL:
        // DuckDB supports a precision of up to 38. If the precision or the scale is not defined
        // (e.g. a NUMBER without precision in Oracle) the value is stored as a double
        if (size > 0 && size <= 38 && digits >= 0 && digits <= size)
        {
          return "DECIMAL(" + size + "," + digits + ")";
        }
        return "DOUBLE";
      case Types.DATE:
        return "DATE";
      case Types.TIME:
      case Types.TIME_WITH_TIMEZONE:
        return "TIME";
      case Types.TIMESTAMP:
        return "TIMESTAMP";
      case Types.TIMESTAMP_WITH_TIMEZONE:
        return "TIMESTAMPTZ";
      case Types.BINARY:
      case Types.VARBINARY:
      case Types.LONGVARBINARY:
      case Types.BLOB:
        return "BLOB";
      default:
        return "VARCHAR";
    }
  }

  private void bind(int index, String duckType, Object value)
    throws SQLException, IOException
  {
    if (value == null)
    {
      insert.setNull(index, Types.NULL);
      return;
    }

    String kind = duckType.startsWith("DECIMAL") ? "DECIMAL" : duckType;
    switch (kind)
    {
      case "BOOLEAN":
        if (value instanceof Boolean)
        {
          insert.setBoolean(index, (Boolean)value);
        }
        else if (value instanceof Number num)
        {
          insert.setBoolean(index, num.intValue() != 0);
        }
        else
        {
          insert.setObject(index, value.toString());
        }
        break;
      case "TINYINT":
      case "SMALLINT":
      case "INTEGER":
      case "BIGINT":
        if (value instanceof Number num && !(value instanceof BigDecimal))
        {
          insert.setLong(index, num.longValue());
        }
        else if (value instanceof BigDecimal bd)
        {
          insert.setBigDecimal(index, bd);
        }
        else
        {
          insert.setObject(index, value.toString());
        }
        break;
      case "FLOAT":
      case "DOUBLE":
        if (value instanceof Number num)
        {
          insert.setDouble(index, num.doubleValue());
        }
        else
        {
          insert.setObject(index, value.toString());
        }
        break;
      case "DECIMAL":
        if (value instanceof BigDecimal)
        {
          insert.setBigDecimal(index, (BigDecimal)value);
        }
        else
        {
          insert.setObject(index, new BigDecimal(value.toString()));
        }
        break;
      case "BLOB":
        insert.setBytes(index, toBytes(value));
        break;
      case "VARCHAR":
        insert.setString(index, toText(value));
        break;
      case "DATE":
        if (value instanceof java.sql.Date || value instanceof java.time.LocalDate)
        {
          insert.setObject(index, value);
        }
        else if (value instanceof java.util.Date date)
        {
          insert.setDate(index, new java.sql.Date(date.getTime()));
        }
        else
        {
          insert.setObject(index, value.toString());
        }
        break;
      case "TIMESTAMPTZ":
        if (value instanceof ZonedDateTime zdt)
        {
          insert.setObject(index, zdt.toOffsetDateTime());
        }
        else if (value instanceof OffsetDateTime || value instanceof java.sql.Timestamp)
        {
          insert.setObject(index, value);
        }
        else if (value instanceof java.util.Date date)
        {
          insert.setTimestamp(index, new java.sql.Timestamp(date.getTime()));
        }
        else
        {
          insert.setObject(index, value.toString());
        }
        break;
      default:
        // TIME and TIMESTAMP
        if (value instanceof ZonedDateTime zdt)
        {
          insert.setObject(index, zdt.toLocalDateTime());
        }
        else if (value instanceof OffsetDateTime odt)
        {
          insert.setObject(index, odt.toLocalDateTime());
        }
        else
        {
          insert.setObject(index, value);
        }
        break;
    }
  }

  private static String toText(Object value)
    throws SQLException
  {
    if (value instanceof String)
    {
      return (String)value;
    }
    if (value instanceof Clob clob)
    {
      return clob.getSubString(1, (int)clob.length());
    }
    if (value instanceof byte[] bytes)
    {
      return new String(bytes, StandardCharsets.UTF_8);
    }
    return value.toString();
  }

  private static byte[] toBytes(Object value)
    throws SQLException, IOException
  {
    if (value instanceof byte[] bytes)
    {
      return bytes;
    }
    if (value instanceof Blob blob)
    {
      return blob.getBytes(1, (int)blob.length());
    }
    if (value instanceof InputStream in)
    {
      try
      {
        return in.readAllBytes();
      }
      finally
      {
        FileUtil.closeQuietely(in);
      }
    }
    return value.toString().getBytes(StandardCharsets.UTF_8);
  }
}
