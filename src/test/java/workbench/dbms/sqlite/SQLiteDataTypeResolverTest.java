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
package workbench.dbms.sqlite;

import java.sql.Types;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class SQLiteDataTypeResolverTest
{

  public SQLiteDataTypeResolverTest()
  {
  }

  @Test
  public void testFixColumnType()
  {
    SQLiteDataTypeResolver resolver = new SQLiteDataTypeResolver();
    assertEquals(Types.DOUBLE, resolver.fixColumnType(Types.VARCHAR, "REAL"));
    assertEquals(Types.DECIMAL, resolver.fixColumnType(Types.VARCHAR, "DECIMAL(10,3)"));
    assertEquals(Types.BLOB, resolver.fixColumnType(Types.VARCHAR, "BLOB"));
  }
}
