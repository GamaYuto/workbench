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
package workbench.util;

import workbench.db.TableIdentifier;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class TableAliasTest
{

  @Test
  public void testAlias()
  {
    String value = "table1";
    TableAlias ta = new TableAlias(value);

    assertEquals("table1", ta.getTable().getTableName());
    assertEquals("table1", ta.getNameToUse());
    assertNull(ta.getAlias());

    value = "table2 t1";
    ta = new TableAlias(value);

    assertEquals("table2", ta.getTable().getTableName());
    assertEquals("t1", ta.getNameToUse());

    value = "table1 as t1";
    ta = new TableAlias(value);

    assertEquals("table1", ta.getTable().getTableName());
    assertEquals("t1", ta.getNameToUse());

    value = "public.table1 as t1";
    ta = new TableAlias(value);

    assertEquals("public", ta.getTable().getSchema());
    assertEquals("table1", ta.getTable().getTableName());
    assertEquals("t1", ta.getNameToUse());
  }

  @Test
  public void testDB2Separator()
  {
    String value = "mylib/table1";
    TableAlias ta = new TableAlias(value, '/', '.');
    assertEquals("mylib/table1", ta.getObjectName());
    TableIdentifier table = ta.getTable();
    assertEquals("mylib", table.getCatalog());
    assertEquals("table1", table.getTableName());
  }

  @Test
  public void testCompare()
  {
    String value = "table1";
    TableAlias ta = new TableAlias(value);
    assertTrue(ta.isTableOrAlias("table1", '.', '.', true));

    value = "table1 t1";
    ta = new TableAlias(value);
    assertTrue(ta.isTableOrAlias("table1", '.', '.', true));
    assertTrue(ta.isTableOrAlias("t1", '.', '.', true));
  }

}
