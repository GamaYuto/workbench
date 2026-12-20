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
package workbench.db;

import workbench.TestUtil;
import workbench.WbTestCase;

import workbench.storage.DataStore;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class JdbcIndexReaderTest
  extends WbTestCase
{
  public JdbcIndexReaderTest()
  {
    super("JdbcIndexReaderTest");
  }

  @AfterEach
  public void cleanup()
    throws Exception
  {
    ConnectionMgr.getInstance().disconnectAll();
  }

  @Test
  public void testGetTableIndexInformation()
    throws Exception
  {
    TestUtil util = getTestUtil();

    WbConnection con = util.getConnection();
    TestUtil.executeScript(con,
      "create table foo (id integer, code varchar(10));\n" +
      "create unique index idx_foo on foo (id, code);\n" +
      "commit;");

    TableIdentifier table = new DbObjectFinder(con).findTable(new TableIdentifier("FOO"));

    DataStore result = con.getMetadata().getIndexReader().getTableIndexInformation(table);
    assertNotNull(result);
    assertTrue(result.getColumnIndex(JdbcIndexReader.COL_NAME_INDEX_NAME) > -1);
    assertTrue(result.getColumnIndex(JdbcIndexReader.COL_NAME_PK_FLAG) > -1);
    assertTrue(result.getColumnIndex(JdbcIndexReader.COL_NAME_UNIQUE_FLAG) > -1);
    assertTrue(result.getColumnIndex(JdbcIndexReader.COL_NAME_DEFINITION) > -1);
    assertTrue(result.getColumnIndex(JdbcIndexReader.COL_NAME_TYPE) > -1);
    assertEquals(1, result.getRowCount());

    String name = result.getValueAsString(0, IndexReader.COLUMN_IDX_TABLE_INDEXLIST_INDEX_NAME);
    assertEquals("IDX_FOO", name);

    String columns = result.getValueAsString(0, IndexReader.COLUMN_IDX_TABLE_INDEXLIST_COL_DEF);
    assertEquals("ID ASC, CODE ASC", columns);

    String unique = result.getValueAsString(0, IndexReader.COLUMN_IDX_TABLE_INDEXLIST_UNIQUE_FLAG);
    assertEquals("YES", unique);

    String pk = result.getValueAsString(0, IndexReader.COLUMN_IDX_TABLE_INDEXLIST_PK_FLAG);
    assertEquals("NO", pk);

    String idxType = result.getValueAsString(0, IndexReader.COLUMN_IDX_TABLE_INDEXLIST_TYPE);
    assertEquals("NORMAL", idxType);
  }

}
