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
import java.time.LocalDate;
import java.util.List;

import workbench.WbTestCase;

import workbench.db.ColumnIdentifier;
import workbench.db.TableIdentifier;

import workbench.storage.DataStore;
import workbench.storage.ResultInfo;

import workbench.util.CollectionUtil;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class Postgres95MergeGeneratorTest
  extends WbTestCase
{

  public Postgres95MergeGeneratorTest()
  {
    super("Postgres95MergeGeneratorTest");
  }

  @Test
  public void testGenerateMerge()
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
    ds.addRowValues(42, "Arthur", "Dent", LocalDate.of(2012,1,1));
    ds.addRowValues(24, "Ford", "Prefect", LocalDate.of(2012,1,2));

    Postgres95MergeGenerator gen = new Postgres95MergeGenerator();

    String result = gen.generateMerge(ds);
    String expected =
      "INSERT INTO person\n" +
      "  (id, fname, lname, dob)\n" +
      "VALUES\n" +
      "  (42, 'Arthur', 'Dent', DATE '2012-01-01'),\n" +
      "  (24, 'Ford', 'Prefect', DATE '2012-01-02')\n" +
      "ON CONFLICT (id) DO UPDATE\n" +
      "  SET fname = EXCLUDED.fname,\n" +
      "      lname = EXCLUDED.lname,\n" +
      "      dob = EXCLUDED.dob";
    assertEquals(expected, result);

    List<ColumnIdentifier> cols = CollectionUtil.arrayList(id, fname, lname);
    gen.setColumns(cols);
    result = gen.generateMerge(ds);

    expected =
      "INSERT INTO person\n" +
      "  (id, fname, lname)\n" +
      "VALUES\n" +
      "  (42, 'Arthur', 'Dent'),\n" +
      "  (24, 'Ford', 'Prefect')\n" +
      "ON CONFLICT (id) DO UPDATE\n" +
      "  SET fname = EXCLUDED.fname,\n" +
      "      lname = EXCLUDED.lname";
    assertEquals(expected, result);

  }

}
