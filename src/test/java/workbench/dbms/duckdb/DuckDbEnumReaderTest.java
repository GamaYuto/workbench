/*
 * This file is part of SQL Workbench/J, https://www.sql-workbench.eu
 *
 * Copyright 2002-2026 Thomas Kellerer.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * You may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */
package workbench.dbms.duckdb;

import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;

import workbench.db.EnumIdentifier;
import workbench.db.WbConnection;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class DuckDbEnumReaderTest
  extends WbTestCase
{

  public DuckDbEnumReaderTest()
  {
    super("DuckDbEnumReaderTest");
  }

  @Test
  public void testGetEnums()
    throws Exception
  {
    WbConnection conn = DuckDbTestUtil.getDuckConnection();
    assertNotNull(conn);
    TestUtil.executeScript(conn,
      """
      create type status as enum ('open', 'pending', 'closed');
      """);

    DuckDbEnumReader reader = new DuckDbEnumReader();
    List<EnumIdentifier> enums = reader.getEnums(conn, null, "status");
    assertEquals(1, enums.size());
    assertEquals("CREATE TYPE status AS ENUM ('open','pending','closed');", enums.get(0).getSource(conn));
  }

}
