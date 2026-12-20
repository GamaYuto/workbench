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
package workbench.dbms.h2database;

import workbench.TestUtil;
import workbench.WbTestCase;

import workbench.db.*;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class H2IndexReaderTest
  extends WbTestCase
{

  public H2IndexReaderTest()
  {
    super("H2IndexReaderTest");
  }

  @AfterAll
  public static void tearDownClass()
    throws Exception
  {
    ConnectionMgr.getInstance().disconnectAll();
  }

  @Test
  public void testGetPrimaryKeyIndex()
    throws Exception
  {
    TestUtil util = getTestUtil();
    WbConnection con = util.getConnection();
    TestUtil.executeScript(con, "create table person (id integer primary key, person_name varchar(100));");
    TableIdentifier tbl = new TableIdentifier("PERSON");
    IndexReader reader = con.getMetadata().getIndexReader();
    assertTrue(reader instanceof H2IndexReader);
    PkDefinition pk = reader.getPrimaryKey(tbl);
    assertNotNull(pk);
    assertEquals(1, pk.getColumns().size());
    assertEquals("ID", pk.getColumns().get(0));
    assertTrue(pk.getPkName().startsWith("CONSTRAINT"));
  }
}
