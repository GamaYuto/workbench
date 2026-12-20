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
package workbench.dbms.postgres;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.PostgresDbTest;

import workbench.db.DbObjectFinder;
import workbench.db.DropType;
import workbench.db.JdbcUtils;
import workbench.db.TableIdentifier;
import workbench.db.TableSourceBuilder;
import workbench.db.TableSourceBuilderFactory;
import workbench.db.WbConnection;

import workbench.sql.parser.ParserType;
import workbench.sql.parser.ScriptParser;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@PostgresDbTest
public class PostgresTableSourceBuilderTest
  extends WbTestCase
{
  private static final String TEST_SCHEMA = "sourcebuilder";

  public PostgresTableSourceBuilderTest()
  {
    super("PostgresTableSourceBuilder");
  }

  @BeforeEach
  public void setup()
    throws Exception
  {
    PostgresTestUtil.initTestCase(TEST_SCHEMA);
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    if (con == null) return;
    TestUtil.executeScript(con,
      """
      create table base_table (id integer, some_data varchar(100));
      alter table base_table add constraint uc_some_data unique (some_data);
      create table child_table (other_data varchar(100)) inherits (base_table);
      create type order_status_type as enum ('new', 'open', 'closed');
      create domain product_price as integer check (value > 0);
      create table more_data (id integer, order_status order_status_type, price product_price);
      commit;
      """);
  }

  @AfterEach
  public void cleanup()
    throws Exception
  {
    PostgresTestUtil.cleanUpTestCase();
  }

  @Test
  public void testSequenceDefault()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    TestUtil.executeScript(con,
      """
      create sequence my_sequence;
      create table seq_test (c1 integer default nextval('my_sequence'));
      alter sequence my_sequence owned by seq_test.c1;
      """);

    TableIdentifier tbl = new DbObjectFinder(con).findTable(new TableIdentifier("seq_test"));
    String ddl = tbl.getSource(con).toString();
//    System.out.println(ddl);
    assertTrue(ddl.contains("DEFAULT nextval('my_sequence"));
  }

  @Test
  public void testComputedColumns()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    if (!JdbcUtils.hasMinimumServerVersion(con, "12")) return;
    assertNotNull(con);
    TestUtil.executeScript(con,
      "create table x (c1 integer, c2 integer, c3 integer generated always as (c1 * c2) stored);" +
      "commit;");

    TableIdentifier tbl = new DbObjectFinder(con).findTable(new TableIdentifier("x"));
    String ddl = tbl.getSource(con).toString();
    assertTrue(ddl.contains(("c3  integer   GENERATED ALWAYS AS (c1 * c2) STORED")));
  }

  @Test
  public void testTableOptions()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);

    TableIdentifier tbl = new TableIdentifier(TEST_SCHEMA, "child_table");
    String sql = tbl.getSource(con).toString();
    assertTrue(sql.contains("INHERITS (base_table)"));

    TestUtil.executeScript(con,
      "create table child_fill (foo_data text) inherits (base_table) with (fillfactor=40);" +
      "commit;");
    tbl = new DbObjectFinder(con).findTable(new TableIdentifier("child_fill"));
    String source = tbl.getSource(con).toString();
    assertTrue(source.contains("INHERITS (base_table)\nWITH (fillfactor=40)"));
  }

  @Test
  public void testIdentity()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    if (!JdbcUtils.hasMinimumServerVersion(con, "11")) return;
    assertNotNull(con);
    TestUtil.executeScript(con,
      "create table " + TEST_SCHEMA + ".identity_test (" +
      "  id integer generated always as identity, " +
      "  some_data varchar(100)" +
      ");\n" +
      "commit;");
    TableIdentifier tbl = new TableIdentifier(TEST_SCHEMA, "identity_test");
    TableIdentifier idTest = new DbObjectFinder(con).findTable(tbl);

    String sql = idTest.getSource(con).toString();
    assertTrue(sql.contains("GENERATED ALWAYS AS IDENTITY"));
  }

  @Test
  public void testSerial()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);
    TestUtil.executeScript(con,
      "create table " + TEST_SCHEMA + ".serial_test (" +
      "  id serial, " +
      "  some_data varchar(100)" +
      ");\n" +
      "commit;");
    TableIdentifier tbl = new TableIdentifier(TEST_SCHEMA, "serial_test");
    TableIdentifier idTest = new DbObjectFinder(con).findTable(tbl);

    String sql = idTest.getSource(con).toString();
    assertTrue(sql.contains("id         serial,"));
  }

  @Test
  public void testDefault()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);
    if (!JdbcUtils.hasMinimumServerVersion(con, "9.4")) return;
    TestUtil.executeScript(con,
      "create sequence " + TEST_SCHEMA + ".default_sequence;\n" +
      "create table " + TEST_SCHEMA + ".default_test (" +
      "  c1 integer default 42, " +
      "  c2 varchar(100) default '42'," +
      "  c3 text default concat('cd', to_char(nextval('" + TEST_SCHEMA + ".default_sequence'), '99999999'))\n " +
      ");\n" +
      "commit;");
    TableIdentifier tbl = new TableIdentifier(TEST_SCHEMA, "default_test");
    TableIdentifier idTest = new DbObjectFinder(con).findTable(tbl);

    String sql = idTest.getSource(con).toString().trim();
    String expected =
      "CREATE TABLE IF NOT EXISTS default_test\n" +
      "(\n" +
      "   c1  integer        DEFAULT 42,\n" +
      "   c2  varchar(100)   DEFAULT '42'::character varying,\n" +
      "   c3  text           DEFAULT concat('cd', to_char(nextval('default_sequence'::regclass), '99999999'::text))\n" +
      ");";
//    System.out.println("====\n" + sql + "\n**** expected ***\n" + expected);
    assertEquals(expected, sql);
  }

  @Test
  public void testColumnOptions()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);

    TableIdentifier tbl = new TableIdentifier(TEST_SCHEMA, "more_data");
    String sql = tbl.getSource(con).toString();
    assertTrue(sql.contains(" enum 'order_status_type':"));
    assertTrue(sql.contains(" domain 'product_price': integer CONSTRAINT product_price_check CHECK (VALUE > 0)"));
  }

  @Test
  public void testUniqueConstraint()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);

    TableIdentifier tbl = new TableIdentifier(TEST_SCHEMA, "base_table");
    String sql = tbl.getSource(con).toString();
    assertTrue(sql.contains("ADD CONSTRAINT uc_some_data UNIQUE (some_data);"));
  }

  @Test
  public void testUnloggedTables()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);
    if (!JdbcUtils.hasMinimumServerVersion(con, "9.1")) return;
    TestUtil.executeScript(con, "create unlogged table no_crash_safe (id integer, some_data varchar(100));");
    TableIdentifier tbl = new DbObjectFinder(con).findTable(new TableIdentifier("no_crash_safe"));
    String source = tbl.getSource(con).toString();
    assertTrue(source.contains("CREATE UNLOGGED TABLE"));
  }

  @Test
  public void testConfigSettings()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);
    TestUtil.executeScript(con, "create table foo_fill (id integer, some_data varchar(100)) with (fillfactor=40);");
    TableIdentifier tbl = new DbObjectFinder(con).findTable(new TableIdentifier("foo_fill"));
    String source = tbl.getSource(con).toString();
    assertTrue(source.contains("fillfactor=40"));
  }

  @Test
  public void testStorage()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);
    DbObjectFinder finder = new DbObjectFinder(con);
    TableIdentifier tbl = finder.findTable(new TableIdentifier("base_table"));
    String source = tbl.getSource(con).toString();
//    System.out.println(source);
    assertFalse(source.contains("SET STORAGE"));

    TestUtil.executeScript(con,
      """
      create table foo_storage (id integer, some_data varchar(100));
      alter table foo_storage alter some_data set storage plain;
      commit;
      """);

    tbl = finder.findTable(new TableIdentifier("foo_storage"));
    source = tbl.getSource(con).toString();
//    System.out.println(source);
    ScriptParser p = new ScriptParser(source, ParserType.Postgres);
    int size = p.getSize();
    assertEquals(2, size);
    assertEquals("ALTER TABLE foo_storage ALTER some_data SET STORAGE PLAIN", p.getCommand(1));
  }

  @Test
  public void testConstraints()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);
    TestUtil.executeScript(con,
      """
      create table one
      (
         id integer primary key,
         some_column integer
      );
      create table other
      (
         id integer primary key,
         some_column integer
      );
      create table two
      (
         id integer primary key,
         one_id integer,
         other_id integer not null,
         constraint fk_two2one foreign key (one_id) references one (id) match full,
          constraint fk_two2other foreign key (other_id) references other (id) deferrable
       );
      comment on constraint fk_two2one on two is 'The foreign key';
      commit;
      """);

    DbObjectFinder finder = new DbObjectFinder(con);
    TableSourceBuilder builder = TableSourceBuilderFactory.getBuilder(con);
    TableIdentifier tableOne = finder.findTable(new TableIdentifier("one"));
    String sourceOne = builder.getTableSource(tableOne, DropType.none, true);
//    System.out.println(sourceOne);
    assertTrue(sourceOne.contains("ADD CONSTRAINT one_pkey"));
    assertTrue(sourceOne.contains("PRIMARY KEY (id)"));

    TableIdentifier tbl = finder.findTable(new TableIdentifier("two"));

    String source = builder.getTableSource(tbl, DropType.none, true);
//    System.out.println(source);
    assertTrue(source.contains("COMMENT ON CONSTRAINT fk_two2one ON two IS 'The foreign key';"));
    assertTrue(source.contains("FOREIGN KEY (one_id) REFERENCES one(id) MATCH FULL"));
    assertTrue(source.contains("FOREIGN KEY (other_id) REFERENCES other(id) DEFERRABLE"));

    builder.setCreateInlineFKConstrants(true);
    source = builder.getTableSource(tbl, DropType.none, true);
//    System.out.println(source);
    assertTrue(source.contains("COMMENT ON CONSTRAINT fk_two2one ON two IS 'The foreign key';"));
  }

  @Test
  public void testQuotedIdentifiers()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);
    TestUtil.executeScript(con,
      """
      create table "Base"
      (
         "Id" integer,
         some_column integer,
         constraint "Base_PK" primary key ("Id")
       );
      create table "Foo_Bar"
      (
         "PK_id" integer,
         "Other_Value" varchar(100),
         some_column integer,
         constraint "Some_PK" primary key ("PK_id", "Other_Value"),
          constraint "Some_FK" foreign key ("PK_id") references "Base"
       );
      comment on table "Foo_Bar" is 'Some witty comment';
      commit;""");

    TableIdentifier tbl = new DbObjectFinder(con).findTable(new TableIdentifier("\"Foo_Bar\""));
    TableSourceBuilder builder = TableSourceBuilderFactory.getBuilder(con);

    String source = builder.getTableSource(tbl, DropType.none, true);
//    System.out.println(source);
    assertTrue(source.startsWith("CREATE TABLE IF NOT EXISTS \"Foo_Bar\""));
    assertTrue(source.contains("ALTER TABLE \"Foo_Bar\""));
    assertTrue(source.contains("ADD CONSTRAINT \"Some_PK\""));
    assertTrue(source.contains("PRIMARY KEY (\"PK_id\", \"Other_Value\")"));
    assertTrue(source.contains("COMMENT ON TABLE \"Foo_Bar\""));
    assertTrue(source.contains("ADD CONSTRAINT \"Some_FK\""));
    assertTrue(source.contains("FOREIGN KEY (\"PK_id\")"));
    assertTrue(source.contains("REFERENCES \"Base\"(\"Id\")"));
  }

}
