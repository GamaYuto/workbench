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
import workbench.resource.Settings;

import workbench.db.ColumnIdentifier;
import workbench.db.TableIdentifier;

import workbench.storage.DataStore;
import workbench.storage.ResultInfo;

import workbench.util.CollectionUtil;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class Firebird20MergeGeneratorTest
  extends WbTestCase
{
  public Firebird20MergeGeneratorTest()
  {
    super("FirebirdMergeGeneratorTest");
  }

  @Test
  public void testGenerateMerge()
  {
    ColumnIdentifier id = new ColumnIdentifier("id", Types.INTEGER);
    id.setIsPkColumn(true);
    ColumnIdentifier fname = new ColumnIdentifier("fname", Types.VARCHAR);
    ColumnIdentifier lname = new ColumnIdentifier("lname", Types.VARCHAR);
    ColumnIdentifier data = new ColumnIdentifier("data", Types.VARCHAR);

    ResultInfo info = new ResultInfo(new ColumnIdentifier[] { id, fname, lname, data });

    TableIdentifier tbl = new TableIdentifier("person");
    info.setUpdateTable(tbl);
    DataStore ds = new DataStore(info);
    ds.forceUpdateTable(tbl);
    ds.addRowValues(42, "Arthur", "Dent", "Foo");
    ds.addRowValues(24, "Ford", "Prefect", "Foo");

    boolean doFormat = Settings.getInstance().getDoFormatInserts();
    Settings.getInstance().setDoFormatInserts(false);
    try
    {
      Firebird20MergeGenerator generator = new Firebird20MergeGenerator();
      List<ColumnIdentifier> cols = CollectionUtil.arrayList(id, lname, fname);
      generator.setColumns(cols);
      String sql = generator.generateMerge(ds);
      String expected =
        "UPDATE OR INSERT INTO person (id,fname,lname) VALUES (42,'Arthur','Dent')\n" +
        "MATCHING (id);\n" +
        "UPDATE OR INSERT INTO person (id,fname,lname) VALUES (24,'Ford','Prefect')\n" +
        "MATCHING (id);";
//      System.out.println("----- expected: \n" + expected + "\n****** result: \n" + sql + "\n-------");
      assertEquals(expected, sql.trim());
    }
    finally
    {
      Settings.getInstance().setDoFormatInserts(doFormat);
    }
  }


}
