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
package workbench.dbms.derby;

import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;

import workbench.db.ConnectionMgr;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class DerbySynonymReaderTest
  extends WbTestCase
{

  public DerbySynonymReaderTest()
  {
    super("DerbySynonymReaderTest");
  }

  @AfterEach
  public void tearDown()
  {
    ConnectionMgr.getInstance().disconnectAll();
  }

  @AfterAll
  public static void afterClass()
  {
    DerbyTestUtil.clearProperties();
  }

  @Test
  public void testGetSynonymList()
    throws Exception
  {
    WbConnection con = DerbyTestUtil.getDerbyConnection(getTestUtil().getBaseDir());
    String sql =
      "create table foo (bar integer);\n" +
      "create synonym foobar for foo;\n";

    TestUtil.executeScript(con, sql);
    con.commit();

    List<TableIdentifier> syns = con.getMetadata().getObjectList(null, new String[] {"SYNONYM" });

    assertNotNull(syns);
    assertEquals(1, syns.size());
    TableIdentifier synonym = syns.get(0);
    assertEquals("FOOBAR", synonym.getTableName());

    TableIdentifier table = con.getMetadata().getSynonymTable(synonym);
    assertNotNull(table);
    assertEquals("FOO", table.getTableName());

    String source = synonym.getSource(con).toString();
    String expected =
        "CREATE SYNONYM APP.FOOBAR\n" +
        "   FOR APP.FOO;";
    assertEquals(expected, source.trim());
  }


}
