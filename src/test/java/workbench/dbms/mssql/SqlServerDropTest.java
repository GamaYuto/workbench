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
package workbench.dbms.mssql;

import java.sql.SQLException;
import java.util.Collections;
import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.MsSQLTest;
import workbench.interfaces.ObjectDropper;

import workbench.db.DbObjectFinder;
import workbench.db.GenericObjectDropper;
import workbench.db.IndexDefinition;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import workbench.sql.parser.ParserType;
import workbench.sql.parser.ScriptParser;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@MsSQLTest
public class SqlServerDropTest
  extends WbTestCase
{

  public SqlServerDropTest()
  {
    super("SqlServerDropTest");
  }

  @BeforeEach
  public void setup()
    throws Exception
  {
    SQLServerTestUtil.initTestcase("SqlServerDropTest");
    WbConnection conn = SQLServerTestUtil.getSQLServerConnection();
    SQLServerTestUtil.dropAllObjects(conn);
    String sql =
      "create table foo \n" +
      "( \n" +
      "   id integer, \n" +
      "   some_data varchar(100) \n" +
      ");\n" +
      "create index idx_foo_1 on foo (id); \n"+
      "create index idx_foo_2 on foo (some_data); \n"  +
      "commit";
    TestUtil.executeScript(conn, sql);
  }

  @AfterEach
  public void cleanup()
    throws Exception
  {
    WbConnection conn = SQLServerTestUtil.getSQLServerConnection();
    SQLServerTestUtil.dropAllObjects(conn);
  }

  @Test
  public void testTableDrop()
    throws SQLException
  {
    WbConnection conn = SQLServerTestUtil.getSQLServerConnection();
    assertNotNull(conn);

    TableIdentifier tbl = new DbObjectFinder(conn).findTable(new TableIdentifier("foo"));
    assertNotNull(tbl);
    ObjectDropper dropper = new GenericObjectDropper();
    dropper.setConnection(conn);
    dropper.setObjects(Collections.singletonList(tbl));

    CharSequence sql = dropper.getScript();
    ScriptParser p = new ScriptParser(sql.toString(), ParserType.SqlServer);
    assertEquals(2, p.getSize());
    String drop = p.getCommand(0);
//    System.out.println(drop);
    assertEquals("IF OBJECT_ID('wb_junit.dbo.foo', 'U') IS NOT NULL DROP TABLE wb_junit.dbo.foo", drop);
    drop = p.getCommand(1);
    assertEquals("COMMIT", drop);

    TestUtil.executeScript(conn, sql.toString());
    tbl = new DbObjectFinder(conn).findTable(new TableIdentifier("foo"));
    assertNull(tbl);
  }

  @Test
  public void testIndexDrop()
    throws SQLException
  {
    WbConnection conn = SQLServerTestUtil.getSQLServerConnection();
    assertNotNull(conn);

    TableIdentifier tbl = new DbObjectFinder(conn).findTable(new TableIdentifier("foo"));
    assertNotNull(tbl);
    List<IndexDefinition> indexes = conn.getMetadata().getIndexReader().getTableIndexList(tbl, false);
    assertNotNull(indexes);

    assertEquals(2, indexes.size());
    ObjectDropper dropper = new GenericObjectDropper();
    dropper.setConnection(conn);
    dropper.setObjects(indexes);
    dropper.setObjectTable(tbl);
    CharSequence sql = dropper.getScript();

    ScriptParser p = new ScriptParser(sql.toString(), ParserType.SqlServer);
    assertEquals(3, p.getSize());
    String drop = p.getCommand(0);
    assertEquals("DROP INDEX idx_foo_1 ON wb_junit.dbo.foo", drop);
    drop = p.getCommand(1);
    assertEquals("DROP INDEX idx_foo_2 ON wb_junit.dbo.foo", drop);
    drop = p.getCommand(2);
    assertEquals("COMMIT", drop);

    TestUtil.executeScript(conn, sql.toString());
    indexes = conn.getMetadata().getIndexReader().getTableIndexList(tbl, false);
    assertTrue(indexes.isEmpty());
  }

}
