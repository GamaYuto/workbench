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

import java.sql.Types;

import workbench.WbTestCase;

import workbench.util.CollectionUtil;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class DatastoreTransposerTest
  extends WbTestCase
{

  public DatastoreTransposerTest()
  {
    super("DatastoreTransposerTest");
  }

  @Test
  public void testLabelColumn()
  {
    String[] cols = new String[] {"dept", "count", "avg_salary"};
    int[] types = new int[] { Types.VARCHAR, Types.INTEGER, Types.INTEGER };
    DataStore data = new DataStore(cols, types);
    data.setResultName("Report");
    data.addRowValues("Finance", 5, 5000);
    data.addRowValues("HR", 1, 2500);
    data.addRowValues("IT", 12, 6400);
    data.addRowValues("DEV", 42, 4200);
    data.addRowValues("Support", 2, 3000);

    DatastoreTransposer transposer = new DatastoreTransposer(data);
    DataStore result = transposer.transposeWithLabel("dept", null, null);

//    expected output:
//                | Finance | HR   | IT     | DEV   | Support
//    ----------- +---------+------+------  +------ +--------
//    count       | 5       | 1    | 12     | 42    | 2
//    avg_salary  | 5000    | 2500 | 6400   | 4200  | 3000

//    DataStorePrinter printer = new DataStorePrinter(result);
//    printer.printTo(System.out);

    assertNotNull(result);
    assertEquals(2, result.getRowCount());
    assertEquals("Finance", result.getColumnName(1));
    assertEquals("HR", result.getColumnName(2));
    assertEquals("IT", result.getColumnName(3));
    assertEquals("DEV", result.getColumnName(4));
    assertEquals("Support", result.getColumnName(5));

    assertEquals("count", result.getValueAsString(0,0));
    assertEquals("avg_salary", result.getValueAsString(1,0));
  }

  @Test
  public void testTransposeRows()
  {
    DataStore data = createDataStore();

    int[] rows = new int[] {0,2};
    DatastoreTransposer transposer = new DatastoreTransposer(data);
    DataStore result = transposer.transposeRows(rows);

//    DataStorePrinter printer = new DataStorePrinter(result);
//    printer.printTo(System.out);

    assertEquals(3, result.getRowCount());
    assertEquals(3, result.getColumnCount());

    assertEquals("Row 1", result.getColumnDisplayName(1));
    assertEquals("Row 3", result.getColumnDisplayName(2));

    assertEquals("1", result.getValueAsString(0, 1));
    assertEquals("Arthur", result.getValueAsString(1, 1));
    assertEquals("Dent", result.getValueAsString(2, 1));

    rows = new int[] {0,1,2};
    transposer = new DatastoreTransposer(data);
    result = transposer.transposeRows(rows);

//    DataStorePrinter printer = new DataStorePrinter(result);
//    printer.printTo(System.out);

    assertEquals(3, result.getRowCount());
    assertEquals(4, result.getColumnCount());
  }

  @Test
  public void testExcludeColumns()
  {
    DataStore data = createDataStore();
    int[] rows = new int[] {0,1,2};
    DatastoreTransposer transposer = new DatastoreTransposer(data);
    transposer.setColumnsToExclude(CollectionUtil.caseInsensitiveSet("firstname"));
    DataStore result = transposer.transposeRows(rows);
//    DataStorePrinter printer = new DataStorePrinter(result);
//    printer.printTo(System.out);
    assertEquals(2, result.getRowCount());
    assertEquals(4, result.getColumnCount());
  }

  private DataStore createDataStore()
  {
    String[] cols = new String[] {"id", "firstname", "lastname" };
    int[] types = new int[] { Types.INTEGER, Types.VARCHAR, Types.VARCHAR };

    DataStore data = new DataStore(cols, types);
    data.addRowValues(1, "Arthur", "Dent");
    data.addRowValues(2, "Ford", "Prefect");
    data.addRowValues(3, "Tricia", "McMillan");
    data.setResultName("Person");
    return data;
  }
}
