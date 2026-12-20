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
package workbench.storage;

import workbench.WbTestCase;

import workbench.db.ColumnIdentifier;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class SourceTableDetectorTest
  extends WbTestCase
{

  public SourceTableDetectorTest()
  {
    super("SourceTableDetectorTest");
  }

  @Test
  public void testColumnsWithoutPrefix()
  {
    String sql =
      """
      SELECT some_column,
             some_id,
             other_id
      FROM some_table
        JOIN other_table ON some_table.some_id = other_table.other_id
      WHERE 1=1
      AND some_table.xid = 42
      --group by 1
      order by some_id
      ;""";

    ColumnIdentifier[] columns = new ColumnIdentifier[] { new ColumnIdentifier("some_column"), new ColumnIdentifier("some_id"), new ColumnIdentifier("other_id") };
    ResultInfo result = new ResultInfo(columns);
    SourceTableDetector detector = new SourceTableDetector();
    detector.checkColumnTables(sql, result, null);
    assertFalse(result.isColumnTableDetected());
  }

  @Test
  public void testCheckColumnTables()
  {
    String sql =
      """
      select f.fid, f.fdata, b.bdata, b.fid
      from foo f
        join bar b on b.fid = f.fid""";

    ColumnIdentifier[] columns = new ColumnIdentifier[] { new ColumnIdentifier("fid"), new ColumnIdentifier("fdata"), new ColumnIdentifier("bdata"), new ColumnIdentifier("fid") };

    ResultInfo result = new ResultInfo(columns);
    SourceTableDetector detector = new SourceTableDetector();
    detector.checkColumnTables(sql, result, null);

    assertTrue(result.isColumnTableDetected());
    assertEquals("foo", result.getColumn(0).getSourceTableName());
    assertEquals("foo", result.getColumn(1).getSourceTableName());
    assertEquals("bar", result.getColumn(2).getSourceTableName());
    assertEquals("bar", result.getColumn(3).getSourceTableName());

    sql =
      """
      select f.fid, f.fdata, b.bdata, b.bid
      from foo f
        join bar b on b.bid = f.fid""";

    columns = new ColumnIdentifier[] { new ColumnIdentifier("fid"), new ColumnIdentifier("fdata"), new ColumnIdentifier("bdata"), new ColumnIdentifier("bid") };

    result = new ResultInfo(columns);
    detector.checkColumnTables(sql, result, null);
    assertTrue(result.isColumnTableDetected());
    assertEquals("foo", result.getColumn(0).getSourceTableName());
    assertEquals("foo", result.getColumn(1).getSourceTableName());
    assertEquals("bar", result.getColumn(2).getSourceTableName());
    assertEquals("bar", result.getColumn(3).getSourceTableName());
  }

  @Test
  public void testFQN()
  {
    String sql =
      """
      select foo.fid, b.bdata
      from public.foo
        join bar b on b.fid = f.fid""";

    ColumnIdentifier[] columns = new ColumnIdentifier[] { new ColumnIdentifier("fid"), new ColumnIdentifier("bdata") };

    ResultInfo result = new ResultInfo(columns);
    SourceTableDetector detector = new SourceTableDetector();
    detector.checkColumnTables(sql, result, null);

    assertTrue(result.isColumnTableDetected());
    assertEquals("public.foo", result.getColumn(0).getSourceTableName());
    assertEquals("bar", result.getColumn(1).getSourceTableName());
  }
}
