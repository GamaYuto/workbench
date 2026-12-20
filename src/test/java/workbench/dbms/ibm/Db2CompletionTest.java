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

import java.sql.SQLException;
import java.util.Set;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.IbmDb2Test;

import workbench.db.TableIdentifier;
import workbench.db.WbConnection;
import workbench.db.objectcache.Namespace;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@IbmDb2Test
public class Db2CompletionTest
  extends WbTestCase
{
  public Db2CompletionTest()
  {
    super("Db2CompletionTest");
  }

  @BeforeAll
  public static void setUpClass()
    throws Exception
  {
    Db2TestUtil.initTestCase();

    WbConnection con = Db2TestUtil.getDb2Connection();
    if (con == null) return;
    String schema = Db2TestUtil.getSchemaName();

    String sql =
      "CREATE TABLE " + schema + ".data1 (pid integer not null primary key, info varchar(100));\n"  +
      "CREATE TABLE " + schema + ".data2 (did integer not null primary key, info varchar(100));\n"  +
      "commit;\n";
    TestUtil.executeScript(con, sql, true);
  }

  @AfterAll
  public static void tearDownClass()
    throws Exception
  {
    Db2TestUtil.cleanUpTestCase();
  }

  @Test
  public void testSelectCompletion()
    throws SQLException
  {
    WbConnection con = Db2TestUtil.getDb2Connection();
    if (con == null) fail("No connection available");

    Namespace nsp = new Namespace(Db2TestUtil.getSchemaName().toLowerCase());
    Set<TableIdentifier> tables = con.getObjectCache().getTables(nsp);
    assertEquals(2, tables.size());
    assertTrue(tables.contains(new TableIdentifier(Db2TestUtil.getSchemaName(), "DATA1")));
    assertTrue(tables.contains(new TableIdentifier(Db2TestUtil.getSchemaName(), "DATA2")));

    tables = con.getObjectCache().getTables(nsp);
    assertEquals(2, tables.size());
    assertTrue(tables.contains(new TableIdentifier(Db2TestUtil.getSchemaName(), "DATA1")));
    assertTrue(tables.contains(new TableIdentifier(Db2TestUtil.getSchemaName(), "DATA2")));
  }

}
