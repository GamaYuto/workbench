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
package workbench.gui.sql;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class RowLimitBarTest
{
  @Test
  public void testNextLimit()
  {
    assertEquals(10000, RowLimitBar.nextLimit(5000));
    assertEquals(200, RowLimitBar.nextLimit(100));
    assertEquals(0, RowLimitBar.nextLimit(0));
    assertEquals(0, RowLimitBar.nextLimit(-1));
    // no overflow: switch to "no limit"
    assertEquals(0, RowLimitBar.nextLimit(Integer.MAX_VALUE));
  }
}
