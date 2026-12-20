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

import workbench.TestUtil;
import workbench.WbTestCase;

import workbench.db.ConnectionMgr;
import workbench.db.DbObjectFinder;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class LookupDataLoaderTest
extends WbTestCase
{
  public LookupDataLoaderTest()
  {
    super("FkValuesRetrieverTest");
  }

  @AfterEach
  public void tearDown()
    throws Exception
  {
    ConnectionMgr.getInstance().disconnectAll();
  }

  @Test
  public void testGetReferencedTable()
    throws Exception
  {
    WbConnection conn = getTestUtil().getConnection();
    TestUtil.executeScript(conn,
      """
      create table address_type (type_id integer primary key, description varchar(100));
      create table address (
           id integer,
           adr_type_id integer,
           details varchar(100),
       foreign key (adr_type_id) references address_type (type_id)
      );
      insert into address_type values (3, 'work');
      insert into address_type values (2, 'private');
      insert into address_type values (1, 'delivery');
      commit;""");

    TableIdentifier tbl = new DbObjectFinder(conn).findTable(new TableIdentifier("ADDRESS"));
    LookupDataLoader retriever = new LookupDataLoader(tbl, "ADR_TYPE_ID");
    retriever.retrieveReferencedTable(conn);
    TableIdentifier result = retriever.getLookupTable();
    assertNotNull(result);
    assertEquals("ADDRESS_TYPE", result.getTableName());
    DataStore data = retriever.getLookupData(conn, 0, null, true);
    assertNotNull(data);
    assertEquals(3, data.getRowCount());
    assertEquals(1, data.getValueAsInt(0, 0, -1));
    assertEquals(2, data.getValueAsInt(1, 0, -1));
    assertEquals(3, data.getValueAsInt(2, 0, -1));
  }

}
