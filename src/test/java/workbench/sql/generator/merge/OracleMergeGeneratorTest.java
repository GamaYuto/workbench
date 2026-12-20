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
import workbench.storage.RowDataContainer;

import workbench.util.CollectionUtil;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class OracleMergeGeneratorTest
  extends WbTestCase
{
  public OracleMergeGeneratorTest()
  {
    super("OracleMergeGeneratorTest");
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

    OracleMergeGenerator generator = new OracleMergeGenerator();
    String sql = generator.generateMerge(ds);
    String expected =
      "MERGE INTO person ut\n" +
      "USING (\n" +
      "  SELECT 42 AS id, 'Arthur' AS fname, 'Dent' AS lname FROM dual\n" +
      "  UNION ALL\n" +
      "  SELECT 24, 'Ford', 'Prefect' FROM dual\n" +
      ") md ON (ut.id = md.id)\n" +
      "WHEN MATCHED THEN UPDATE\n" +
      "     SET fname = md.fname,\n" +
      "         lname = md.lname\n" +
      "WHEN NOT MATCHED THEN\n" +
      "  INSERT (id, fname, lname)\n" +
      "  VALUES (md.id, md.fname, md.lname);";
//    System.out.println("----- expected: \n" + expected + "\n****** result: \n" + sql + "\n-------");
    assertEquals(expected, sql.trim());

    List<ColumnIdentifier> cols = CollectionUtil.arrayList(id, lname);
    generator.setColumns(cols);
    String sql2 = generator.generateMerge(ds);
    String expected2 =
      "MERGE INTO person ut\n" +
      "USING (\n" +
      "  SELECT 42 AS id, 'Dent' AS lname FROM dual\n" +
      "  UNION ALL\n" +
      "  SELECT 24, 'Prefect' FROM dual\n" +
      ") md ON (ut.id = md.id)\n" +
      "WHEN MATCHED THEN UPDATE\n" +
      "     SET lname = md.lname\n" +
      "WHEN NOT MATCHED THEN\n" +
      "  INSERT (id, lname)\n" +
      "  VALUES (md.id, md.lname);";

    assertEquals(expected2, sql2.trim());

    generator.setColumns(null);
    RowDataContainer selected = RowDataContainer.Factory.createContainer(ds, new int[] {0});
    sql = generator.generateMerge(selected);
    assertNotNull(sql);

    expected =
      "MERGE INTO person ut\n" +
      "USING (\n" +
      "  SELECT 42 AS id, 'Arthur' AS fname, 'Dent' AS lname FROM dual\n" +
      ") md ON (ut.id = md.id)\n" +
      "WHEN MATCHED THEN UPDATE\n" +
      "     SET fname = md.fname,\n" +
      "         lname = md.lname\n" +
      "WHEN NOT MATCHED THEN\n" +
      "  INSERT (id, fname, lname)\n" +
      "  VALUES (md.id, md.fname, md.lname);";
//    System.out.println("----- expected: \n" + expected + "\n****** result: \n" + sql + "\n-------");
    assertEquals(expected, sql.trim());
  }

  @Test
  public void testIncremental()
  {
    ColumnIdentifier id = new ColumnIdentifier("id", Types.INTEGER);
    id.setIsPkColumn(true);
    ColumnIdentifier fname = new ColumnIdentifier("fname", Types.VARCHAR);
    ColumnIdentifier lname = new ColumnIdentifier("lname", Types.VARCHAR);
    ColumnIdentifier dob = new ColumnIdentifier("dob", Types.DATE);
    ResultInfo info = new ResultInfo(new ColumnIdentifier[] { id, fname, lname, dob });

    TableIdentifier tbl = new TableIdentifier("person");
    info.setUpdateTable(tbl);
    DataStore ds = new DataStore(info);
    ds.forceUpdateTable(tbl);
    ds.addRowValues(42, "Arthur", "Dent");
    ds.addRowValues(24, "Ford", "Prefect");

    List<ColumnIdentifier> cols = CollectionUtil.arrayList(id, fname, lname);
    OracleMergeGenerator generator = new OracleMergeGenerator();
    generator.setColumns(cols);
    StringBuilder result = new StringBuilder(100);
    String part = generator.generateMergeStart(ds);
    result.append(part);
    part = generator.addRow(info, ds.getRow(0), 0);
    result.append(part);

    part = generator.addRow(info, ds.getRow(1), 1);
    result.append(part);

    result.append(generator.generateMergeEnd(ds));

    String expected =
      "MERGE INTO person ut\n" +
      "USING (\n" +
      "  SELECT 42 AS id, 'Arthur' AS fname, 'Dent' AS lname FROM dual\n" +
      "  UNION ALL\n" +
      "  SELECT 24, 'Ford', 'Prefect' FROM dual\n" +
      ") md ON (ut.id = md.id)\n" +
      "WHEN MATCHED THEN UPDATE\n" +
      "     SET fname = md.fname,\n" +
      "         lname = md.lname\n" +
      "WHEN NOT MATCHED THEN\n" +
      "  INSERT (id, fname, lname)\n" +
      "  VALUES (md.id, md.fname, md.lname);";
//    System.out.println("----- expected: \n" + expected + "\n****** result: \n" + result.toString() + "\n-------");
    assertEquals(expected, result.toString().trim());
  }
}
