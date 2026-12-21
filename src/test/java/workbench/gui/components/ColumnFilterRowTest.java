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
package workbench.gui.components;

import java.sql.Types;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import workbench.storage.DataStore;
import workbench.storage.filter.FilterExpression;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ColumnFilterRowTest
{
  private DataStore createData()
  {
    DataStore ds = new DataStore(new String[] {"ID", "NAME", "CITY", "BORN"},
                                 new int[] {Types.INTEGER, Types.VARCHAR, Types.VARCHAR, Types.DATE});
    int row = ds.addRow();
    ds.setValue(row, 0, 1);
    ds.setValue(row, 1, "Arthur Dent");
    ds.setValue(row, 2, "Cottington");
    ds.setValue(row, 3, java.sql.Date.valueOf("1966-05-12"));

    row = ds.addRow();
    ds.setValue(row, 0, 42);
    ds.setValue(row, 1, "Zaphod Beeblebrox");
    ds.setValue(row, 2, "Betelgeuse");
    ds.setValue(row, 3, java.sql.Date.valueOf("1970-01-01"));

    row = ds.addRow();
    ds.setValue(row, 0, 142);
    ds.setValue(row, 1, "Ford Prefect");
    ds.setValue(row, 2, "Betelgeuse");
    ds.setValue(row, 3, null);
    return ds;
  }

  private static final List<String> COLUMNS = Arrays.asList("ID", "NAME", "CITY", "BORN");

  @Test
  public void testNoTextNoFilter()
  {
    assertNull(ColumnFilterRow.createFilter(COLUMNS, Arrays.asList("", "", "", "")));
    assertNull(ColumnFilterRow.createFilter(COLUMNS, Arrays.asList("  ", null, "", " ")));
    assertNull(ColumnFilterRow.createFilter(COLUMNS, Collections.emptyList()));
    assertNull(ColumnFilterRow.createFilter(Collections.emptyList(), Collections.emptyList()));
  }

  @Test
  public void testTextColumn()
  {
    DataStore ds = createData();

    // case is ignored, the text can be anywhere in the value
    FilterExpression filter = ColumnFilterRow.createFilter(COLUMNS, Arrays.asList("", "ZAPH", "", ""));
    assertNotNull(filter);
    ds.applyFilter(filter);
    assertEquals(1, ds.getRowCount());
    assertEquals("Zaphod Beeblebrox", ds.getValueAsString(0, 1));

    filter = ColumnFilterRow.createFilter(COLUMNS, Arrays.asList("", "ford", "", ""));
    ds.applyFilter(filter);
    assertEquals(1, ds.getRowCount());
    assertEquals("Ford Prefect", ds.getValueAsString(0, 1));

    filter = ColumnFilterRow.createFilter(COLUMNS, Arrays.asList("", "e", "", ""));
    ds.applyFilter(filter);
    assertEquals(3, ds.getRowCount());
  }

  @Test
  public void testSeveralColumnsMustAllMatch()
  {
    DataStore ds = createData();

    FilterExpression filter = ColumnFilterRow.createFilter(COLUMNS, Arrays.asList("", "", "betel", ""));
    ds.applyFilter(filter);
    assertEquals(2, ds.getRowCount());

    filter = ColumnFilterRow.createFilter(COLUMNS, Arrays.asList("", "ford", "betel", ""));
    ds.applyFilter(filter);
    assertEquals(1, ds.getRowCount());

    filter = ColumnFilterRow.createFilter(COLUMNS, Arrays.asList("", "arthur", "betel", ""));
    ds.applyFilter(filter);
    assertEquals(0, ds.getRowCount());
  }

  @Test
  public void testNumbersAndDates()
  {
    DataStore ds = createData();

    // numbers are compared by their text, so "42" is found in 42 but also in 142
    FilterExpression filter = ColumnFilterRow.createFilter(COLUMNS, Arrays.asList("42", "", "", ""));
    ds.applyFilter(filter);
    assertEquals(2, ds.getRowCount());

    ds.clearFilter();
    assertEquals(3, ds.getRowCount());

    filter = ColumnFilterRow.createFilter(COLUMNS, Arrays.asList("", "", "", "1966"));
    ds.applyFilter(filter);
    assertEquals(1, ds.getRowCount());
    assertEquals("Arthur Dent", ds.getValueAsString(0, 1));

    // rows without a value in the column are not displayed as soon as there is a filter for that column
    filter = ColumnFilterRow.createFilter(COLUMNS, Arrays.asList("", "", "", "19"));
    ds.applyFilter(filter);
    assertEquals(2, ds.getRowCount());
  }

  @Test
  public void testColumnNamesAreCaseInsensitive()
  {
    DataStore ds = createData();
    FilterExpression filter = ColumnFilterRow.createFilter(Arrays.asList("name"), Arrays.asList("dent"));
    ds.applyFilter(filter);
    assertEquals(1, ds.getRowCount());
  }
}
