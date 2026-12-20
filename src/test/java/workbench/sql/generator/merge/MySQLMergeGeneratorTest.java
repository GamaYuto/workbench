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
package workbench.sql.generator.merge;

import java.sql.Types;
import java.util.List;

import workbench.WbTestCase;

import workbench.db.ColumnIdentifier;
import workbench.db.TableIdentifier;

import workbench.storage.DataStore;
import workbench.storage.ResultInfo;

import workbench.util.CollectionUtil;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class MySQLMergeGeneratorTest
  extends WbTestCase
{
  public MySQLMergeGeneratorTest()
  {
    super("MySQLMergeGeneratorTest");
  }

  @Test
  public void testGenerateMerge()
  {
    ColumnIdentifier id = new ColumnIdentifier("id", Types.INTEGER);
    id.setIsPkColumn(true);
    ColumnIdentifier fname = new ColumnIdentifier("fname", Types.VARCHAR);
    ColumnIdentifier lname = new ColumnIdentifier("lname", Types.VARCHAR);
    ResultInfo info = new ResultInfo(new ColumnIdentifier[] { id, fname, lname });

    TableIdentifier tbl = new TableIdentifier("person");
    info.setUpdateTable(tbl);
    DataStore ds = new DataStore(info);
    ds.forceUpdateTable(tbl);
    ds.addRowValues(42, "Arthur", "Dent");
    ds.addRowValues(24, "Ford", "Prefect");

    MySQLMergeGenerator generator = new MySQLMergeGenerator();
    String sql = generator.generateMerge(ds);

    String expected =
      "INSERT INTO person\n" +
      "  (id, fname, lname)\n" +
      "VALUES\n" +
      "  (42,'Arthur','Dent'),\n" +
      "  (24,'Ford','Prefect')\n" +
      "ON DUPLICATE KEY UPDATE\n" +
      "  fname = values(fname),\n" +
      "  lname = values(lname);";
    assertEquals(expected, sql);

    List<ColumnIdentifier> cols = CollectionUtil.arrayList(id, lname);
    generator.setColumns(cols);
    String sql2 = generator.generateMerge(ds);
//    System.out.println(sql2);
    String expected2 =
      "INSERT INTO person\n" +
      "  (id, lname)\n" +
      "VALUES\n" +
      "  (42,'Dent'),\n" +
      "  (24,'Prefect')\n" +
      "ON DUPLICATE KEY UPDATE\n" +
      "  lname = values(lname);";
    assertEquals(expected2, sql2);
  }

  @Test
  public void testIncremental()
  {
    ColumnIdentifier id = new ColumnIdentifier("id", Types.INTEGER);
    id.setIsPkColumn(true);
    ColumnIdentifier fname = new ColumnIdentifier("fname", Types.VARCHAR);
    ColumnIdentifier lname = new ColumnIdentifier("lname", Types.VARCHAR);
    ResultInfo info = new ResultInfo(new ColumnIdentifier[] { id, fname, lname });

    TableIdentifier tbl = new TableIdentifier("person");
    info.setUpdateTable(tbl);
    DataStore ds = new DataStore(info);
    ds.forceUpdateTable(tbl);
    ds.addRowValues(42, "Arthur", "Dent");
    ds.addRowValues(24, "Ford", "Prefect");

    MySQLMergeGenerator generator = new MySQLMergeGenerator();
    StringBuilder result = new StringBuilder(100);
    String part = generator.generateMergeStart(ds);

    result.append(part);
    part = generator.addRow(info, ds.getRow(0), 0);
    result.append(part);

    part = generator.addRow(info, ds.getRow(1), 1);
    result.append(part);

    part = generator.generateMergeEnd(ds);
    result.append(part);

    String expected =
      "INSERT INTO person\n" +
      "  (id, fname, lname)\n" +
      "VALUES\n" +
      "  (42,'Arthur','Dent'),\n" +
      "  (24,'Ford','Prefect')\n" +
      "ON DUPLICATE KEY UPDATE\n" +
      "  fname = values(fname),\n" +
      "  lname = values(lname);";
    assertEquals(expected, result.toString());
  }
}
