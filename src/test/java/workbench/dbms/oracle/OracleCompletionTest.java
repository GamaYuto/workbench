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
package workbench.dbms.oracle;

import java.sql.SQLException;
import java.util.List;
import java.util.Set;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.OracleDbTest;

import workbench.db.TableIdentifier;
import workbench.db.WbConnection;
import workbench.db.objectcache.Namespace;

import workbench.gui.completion.BaseAnalyzer;
import workbench.gui.completion.SelectAnalyzer;
import workbench.gui.completion.StatementContext;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@OracleDbTest
public class OracleCompletionTest
  extends WbTestCase
{

  public OracleCompletionTest()
  {
    super("OracleCompletionTest");
  }

  @BeforeAll
  public static void setUpClass()
    throws Exception
  {
    OracleTestUtil.initTestCase();

    WbConnection con = OracleTestUtil.getOracleConnection();
    Assumptions.assumeTrue(con != null);

    String sql =
      """
      CREATE TABLE data ( id integer primary key, info varchar(100));
      insert into data (id, info) values (1, 'gargleblaster');
      commit;
      """;
    TestUtil.executeScript(con, sql);
  }

  @AfterAll
  public static void tearDownClass()
    throws Exception
  {
    OracleTestUtil.cleanUpTestCase();
  }

  @Test
  public void testSelectCompletion()
    throws SQLException
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con);

    String sql = "select  from  ";
    StatementContext context = new StatementContext(con, sql, sql.indexOf("from") + "from".length() + 1);
    BaseAnalyzer analyzer = context.getAnalyzer();
    assertTrue(analyzer instanceof SelectAnalyzer);
    List data = context.getData();
    assertNotNull(data);
    assertEquals(1, data.size());

    sql = "select  from data";
    context = new StatementContext(con, sql, sql.indexOf("select") + "select".length() + 1);
    analyzer = context.getAnalyzer();
    data = context.getData();
    assertNotNull(data);
    assertEquals(3, data.size());

    sql = "select  from " + OracleTestUtil.SCHEMA_NAME + ".";
    context = new StatementContext(con, sql, sql.indexOf('.') + 1);
    analyzer = context.getAnalyzer();
    data = context.getData();
    assertNotNull(data);
    assertEquals(1, data.size());

    sql = "select data. from data";
    context = new StatementContext(con, sql, sql.indexOf('.') + 1);
    analyzer = context.getAnalyzer();
    data = context.getData();
    assertNotNull(data);
    assertEquals(3, data.size());

    Namespace nsp = new Namespace(OracleTestUtil.SCHEMA_NAME.toLowerCase());
    Set<TableIdentifier> tables = con.getObjectCache().getTables(nsp);
    assertEquals(1, tables.size());
    assertTrue(tables.contains(new TableIdentifier("DATA")));

    tables = con.getObjectCache().getTables(nsp);
    assertEquals(1, tables.size());
    assertTrue(tables.contains(new TableIdentifier("DATA")));

  }

  @Test
  public void testDelete()
    throws SQLException
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con);

    String sql = "delete from  ";
    StatementContext context = new StatementContext(con, sql, sql.indexOf("from") + "from".length() + 1);
    List data = context.getData();
    assertNotNull(data);
    assertEquals(1, data.size());
    assertTrue(data.get(0) instanceof TableIdentifier);
    TableIdentifier tbl = (TableIdentifier)data.get(0);
    assertEquals("DATA", tbl.getTableName());
  }

  @Test
  public void testInsert()
    throws SQLException
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con);

    String sql = "insert into ";
    StatementContext context = new StatementContext(con, sql, sql.indexOf("into") + "into".length() + 1);
    List data = context.getData();
    assertNotNull(data);
    assertEquals(1, data.size());
    assertTrue(data.get(0) instanceof TableIdentifier);
    TableIdentifier tbl = (TableIdentifier)data.get(0);
    assertEquals("DATA", tbl.getTableName());

    sql = "insert into data (   ) values ";
    context = new StatementContext(con, sql, sql.indexOf('(') + 2);
    data = context.getData();
    assertNotNull(data);
    assertEquals(2, data.size());
  }

}
