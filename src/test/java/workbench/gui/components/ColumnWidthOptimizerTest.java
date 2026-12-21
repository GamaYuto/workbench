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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ColumnWidthOptimizerTest
{
  @Test
  public void testSmallResultUsesAllRows()
  {
    int[] rows = ColumnWidthOptimizer.getRowsToCheck(5, 2000);
    assertArrayEquals(new int[]{0, 1, 2, 3, 4}, rows);
    assertEquals(0, ColumnWidthOptimizer.getRowsToCheck(0, 2000).length);
  }

  @Test
  public void testZeroLimitUsesAllRows()
  {
    assertEquals(150000, ColumnWidthOptimizer.getRowsToCheck(150000, 0).length);
  }

  @Test
  public void testSample()
  {
    int[] rows = ColumnWidthOptimizer.getRowsToCheck(100000, 2000);
    assertEquals(2000, rows.length);
    // first half: the first 1000 rows
    for (int i = 0; i < 1000; i++)
    {
      assertEquals(i, rows[i]);
    }
    // the rest is spread over the remaining rows and ends with the last row
    assertEquals(1000, rows[1000]);
    assertEquals(99999, rows[1999]);
    for (int i = 1; i < rows.length; i++)
    {
      assertTrue(rows[i] > rows[i - 1], "rows must be increasing");
      assertTrue(rows[i] < 100000);
    }
  }

  @Test
  public void testLimitOfOne()
  {
    int[] rows = ColumnWidthOptimizer.getRowsToCheck(10, 1);
    assertArrayEquals(new int[]{9}, rows);
  }
}
