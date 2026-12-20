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
package workbench.dbms.ibm;

import workbench.TestUtil;
import workbench.dbms.IbmDb2Test;

import workbench.db.ReaderFactory;
import workbench.db.TableIdentifier;
import workbench.db.ViewReader;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@IbmDb2Test
public class Db2ViewReaderTest
{

  @BeforeAll
  public static void setUpClass()
    throws Exception
  {
    Db2TestUtil.initTestCase();

    WbConnection conn = Db2TestUtil.getDb2Connection();
    if (conn == null) return;

    String schema = Db2TestUtil.getSchemaName();

    String sql =
      "CREATE TABLE " + schema + ".person (id integer, firstname varchar(50), lastname varchar(50)); \n" +
      "CREATE VIEW " + schema + ".v_person AS SELECT * FROM wbjunit.person; \n" +
      "comment on table  " + schema + ".v_person is 'a smart description';\n" +
      "commit;\n";
    TestUtil.executeScript(conn, sql);
  }

  @AfterAll
  public static void tearDownClass()
    throws Exception
  {
    Db2TestUtil.cleanUpTestCase();
  }

  @Test
  public void testGetViewGrantSql()
    throws Exception
  {
    WbConnection conn = Db2TestUtil.getDb2Connection();
    if (conn == null) fail("No connection available");

    String schema = Db2TestUtil.getSchemaName();

    TableIdentifier view = new TableIdentifier(schema, "V_PERSON");
    view.setType("VIEW");
    ViewReader reader = ReaderFactory.createViewReader(conn);
    CharSequence source = reader.getExtendedViewSource(view);
    assertNotNull(source);
    String sql = source.toString();
    assertTrue(sql.contains("FROM wbjunit.person"));
    assertTrue(sql.contains("'a smart description'"));
  }

}
