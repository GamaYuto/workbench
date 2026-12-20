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
package workbench.dbms.hsqldb;

import workbench.WbTestCase;

import workbench.db.ColumnIdentifier;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class HsqlArrayHandlerTest
  extends WbTestCase
{

  public HsqlArrayHandlerTest()
  {
    super("HsqlArrayHandlerTest");
  }

  @Test
  public void testGetBaseType()
    throws Exception
  {
    ColumnIdentifier col = new ColumnIdentifier("xlist", java.sql.Types.ARRAY);
    col.setDbmsType("VARCHAR(10) ARRAY[10]");
    HsqlArrayHandler handler = new HsqlArrayHandler(null);

    String baseType = handler.getBaseType(col);
    assertEquals("VARCHAR", baseType);

    col = new ColumnIdentifier("xlist", java.sql.Types.ARRAY);
    col.setDbmsType("INTEGER ARRAY");
    baseType = handler.getBaseType(col);
    assertEquals("INTEGER", baseType);
  }

  @Test
  public void createArray()
    throws Exception
  {
    String input = "[1,2,3]";
    HsqlArrayHandler handler = new HsqlArrayHandler(null);
    Object[] data = handler.createArray(input, "INTEGER");
    assertNotNull(data);
    assertEquals(3, data.length);
    assertTrue(data[0] instanceof Number);

    input = "['foo','arthur''s house']";
    data = handler.createArray(input, "VARCHAR");
    assertNotNull(data);
    assertEquals(2, data.length);
    assertEquals("foo", data[0]);
    assertEquals("arthur's house", data[1]);
  }
}
