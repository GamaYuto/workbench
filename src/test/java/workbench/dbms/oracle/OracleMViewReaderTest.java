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

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.OracleDbTest;

import workbench.db.DbMetadata;
import workbench.db.DbObjectFinder;
import workbench.db.DropType;
import workbench.db.TableDefinition;
import workbench.db.TableIdentifier;
import workbench.db.TableSourceBuilder;
import workbench.db.TableSourceBuilderFactory;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@OracleDbTest
public class OracleMViewReaderTest
  extends WbTestCase
{

  public OracleMViewReaderTest()
  {
    super("OracleMViewReaderTest");
  }

  @BeforeEach
  public void setUpClass()
    throws Exception
  {
    OracleTestUtil.initTestCase();
  }

  @AfterEach
  public void tearDownTest()
    throws Exception
  {
    OracleTestUtil.cleanUpTestCase();
  }

  @Test
  public void testPartitionedMview()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con, "Oracle not available");

    String sql =
      """
      CREATE table person (id integer primary key, name varchar(100));create materialized view mv_person
        partition by list (id)
        (
           partition p_1 values (1),
          partition p_2 values (2)
        )
        build deferred
        refresh complete on demand with rowid
        enable query rewrite
      as
      select * from person;
      """;
    TestUtil.executeScript(con, sql);
    TableIdentifier mview = new DbObjectFinder(con).findObject(new TableIdentifier("MV_PERSON"));
    TableSourceBuilder builder = TableSourceBuilderFactory.getBuilder(con);
    String source = builder.getTableSource(mview, DropType.none, false);
    assertNotNull(source);
//    System.out.println(source);
    String expected =
      """
      CREATE MATERIALIZED VIEW MV_PERSON
        PARTITION BY LIST (ID)
        (
          PARTITION P_1 VALUES (1),
          PARTITION P_2 VALUES (2)
        )
        BUILD DEFERRED
        REFRESH COMPLETE ON DEMAND WITH ROWID
        ENABLE QUERY REWRITE
      AS
      SELECT PERSON.ID ID,PERSON.NAME NAME FROM PERSON PERSON;""";
    assertEquals(expected, source.trim());
  }

  @Test
  public void testGetMViewSource1()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con, "Oracle not available");

    String sql =
      """
      CREATE table person (id integer primary key, name varchar(100));create materialized view v_person
        build immediate
        refresh complete on demand with rowid
        enable query rewrite
      as
      select * from person;
      """;
    TestUtil.executeScript(con, sql, true);
    DbObjectFinder finder = new DbObjectFinder(con);
    TableIdentifier mview = finder.findObject(new TableIdentifier("V_PERSON"));
    assertEquals(DbMetadata.MVIEW_NAME, mview.getType());
    TableDefinition def = con.getMetadata().getTableDefinition(mview);
    OracleMViewReader reader = new OracleMViewReader();
    String source = reader.getMViewSource(con, def, null, DropType.none, true).toString();
//    System.out.println(source);
    String expected =
      """
      CREATE MATERIALIZED VIEW V_PERSON
      (
        ID,
        NAME
      )
        TABLESPACE USERS
        BUILD IMMEDIATE
        REFRESH COMPLETE ON DEMAND WITH ROWID
        ENABLE QUERY REWRITE
      AS
      SELECT PERSON.ID ID,PERSON.NAME NAME FROM PERSON PERSON;""";
    assertEquals(expected, source.trim());

    TestUtil.executeScript(con,
      "comment on materialized view v_person is 'the mview';\n"+
      "comment on column v_person.id is 'the person PK';\n");

    mview = finder.findObject(new TableIdentifier("V_PERSON"));
    def = con.getMetadata().getTableDefinition(mview);
    expected += "\n\n" +
      "COMMENT ON MATERIALIZED VIEW V_PERSON IS 'the mview';\n"+
      "COMMENT ON COLUMN V_PERSON.ID IS 'the person PK';";
    source = con.getMetadata().getViewReader().getExtendedViewSource(def, DropType.none, false).toString().trim();
    assertEquals(expected, source);
  }

  @Test
  public void testGetMViewSource2()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    if (con == null) return;
    String sql =
      """
      CREATE table person (id integer primary key, name varchar(100));
      create materialized view v_person
        build deferred
        refresh force on commit with primary key
        disable query rewrite
      as
      select * from person;""";
    TestUtil.executeScript(con, sql);
    TableIdentifier mview = new DbObjectFinder(con).findObject(new TableIdentifier("V_PERSON"));
    TableSourceBuilder builder = TableSourceBuilderFactory.getBuilder(con);
    String source = builder.getTableSource(mview, DropType.none, false);
    assertNotNull(source);
    String expected =
      """
      CREATE MATERIALIZED VIEW V_PERSON
        TABLESPACE USERS
        BUILD DEFERRED
        REFRESH FORCE ON COMMIT WITH PRIMARY KEY
        DISABLE QUERY REWRITE
      AS
      SELECT PERSON.ID ID,PERSON.NAME NAME FROM PERSON PERSON;""";
    assertEquals(expected, source.trim());
  }

  @Test
  public void testGetMViewSource3()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    if (con == null) return;
    String sql =
      """
      CREATE table person (id integer primary key, name varchar(100));
      create table v_person (id integer primary key, name varchar(100));
      create materialized view v_person
        on prebuilt table
         refresh force on commit with primary key
        disable query rewrite
      as
      select * from person;""";
    TestUtil.executeScript(con, sql);
    TableIdentifier mview = new DbObjectFinder(con).findObject(new TableIdentifier("V_PERSON"));
    TableSourceBuilder builder = TableSourceBuilderFactory.getBuilder(con);
    String source = builder.getTableSource(mview, DropType.none, false);
    assertNotNull(source);
    String expected =
      """
      CREATE MATERIALIZED VIEW V_PERSON
        ON PREBUILT TABLE
        REFRESH FORCE ON COMMIT WITH PRIMARY KEY
        DISABLE QUERY REWRITE
      AS
      SELECT PERSON.ID ID,PERSON.NAME NAME FROM PERSON PERSON;""";
//    System.out.println(source.trim() +"\n*********\n" +expected);
    assertEquals(expected, source.trim());
  }

  @Test
  public void testRefreshSource()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    if (con == null) return;
    String sql =
      """
      CREATE TABLE person (id integer);
       create materialized view mv_person
      refresh complete
      start with sysdate next round(sysdate + 1) + 5/24
      as
      select count(*)
      from person
      ;""";

    TestUtil.executeScript(con, sql);
    TableIdentifier mview = new DbObjectFinder(con).findObject(new TableIdentifier("MV_PERSON"));
    TableSourceBuilder builder = TableSourceBuilderFactory.getBuilder(con);
    String source = builder.getTableSource(mview, DropType.none, false);
    assertNotNull(source);
    String expected =
      """
      CREATE MATERIALIZED VIEW MV_PERSON
        TABLESPACE USERS
        BUILD IMMEDIATE
        REFRESH COMPLETE ON DEMAND WITH ROWID
        NEXT round(sysdate + 1) + 5/24
        DISABLE QUERY REWRITE
      AS
      select count(*)
      from person;""";
//    System.out.println("***\n"+expected + "\n++++\n" + source);
    assertEquals(expected, source.trim());
  }
}
