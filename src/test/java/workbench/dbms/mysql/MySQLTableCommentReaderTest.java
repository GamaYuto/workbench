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
package workbench.dbms.mysql;

import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.MySQLTest;
import workbench.resource.Settings;

import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@MySQLTest
public class MySQLTableCommentReaderTest
  extends WbTestCase
{

  public MySQLTableCommentReaderTest()
  {
    super("MySQLTableCommentReaderTest");
  }

  @BeforeAll
  public static void setUpClass()
    throws Exception
  {
    MySQLTestUtil.initTestcase("MySQLTableCommentReaderTest");
    WbConnection con = MySQLTestUtil.getMySQLConnection();

    String sql =
      "CREATE TABLE aaa_one (id integer) COMMENT 'first table';\n" +
      "CREATE TABLE bbb_two (id2 integer) COMMENT 'other table';";
    TestUtil.executeScript(con, sql);
  }

  @AfterAll
  public static void tearDownClass()
    throws Exception
  {
    WbConnection con = MySQLTestUtil.getMySQLConnection();

    String sql =
      "DROP TABLE aaa_one;\n" +
      "DROP TABLE bbb_two;";
    TestUtil.executeScript(con, sql);
    MySQLTestUtil.cleanUpTestCase();
  }

  @Test
  public void testReadRemarks()
    throws Exception
  {
    Settings.getInstance().setProperty("workbench.db.mysql.tablecomments.retrieve", true);
    WbConnection con = MySQLTestUtil.getMySQLConnection();
    assertNotNull(con);

    List<TableIdentifier> tables = con.getMetadata().getTableList("*", MySQLTestUtil.DB_NAME);
    assertEquals(2, tables.size());
    assertEquals("first table", tables.get(0).getComment());
    assertEquals("other table", tables.get(1).getComment());
  }
}
