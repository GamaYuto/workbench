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

import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.PostgresDbTest;

import workbench.db.GenericObjectDropper;
import workbench.db.JdbcUtils;
import workbench.db.ProcedureDefinition;
import workbench.db.ProcedureReader;
import workbench.db.RoutineType;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import workbench.storage.DataStore;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@PostgresDbTest
public class PostgresProcedureReaderTest
  extends WbTestCase
{
  private static final String TEST_ID = "procreadertest";

  public PostgresProcedureReaderTest()
  {
    super(TEST_ID);
  }

  @BeforeAll
  public static void setUp()
    throws Exception
  {
    PostgresTestUtil.initTestCase(TEST_ID);
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    if (con == null) return;

    String sql =
      """
      CREATE AGGREGATE array_accum(int4)
      (
        sfunc = array_append,
        stype = int[],
        initcond = '{}'
      );
      commit;
      """;
    TestUtil.executeScript(con, sql);

    String fnCreate =
      """
      CREATE FUNCTION fn_answer()
        RETURNS integer
      AS $$
      BEGIN
          RETURN 42;
      END;
      $$ LANGUAGE plpgsql;

      CREATE FUNCTION fn_answer(boost integer)
        RETURNS integer
      AS $$
      BEGIN
          RETURN 42 * boost;
      END;
      $$ LANGUAGE plpgsql;

       CREATE FUNCTION fn_answer(p1 varchar, p2 varchar)
        RETURNS integer
      AS $$
      BEGIN
          RETURN 42;
      END;
      $$ LANGUAGE plpgsql;

      commit;
      """;
    TestUtil.executeScript(con, fnCreate);

    String tables =
      """
      create schema s1;
      create schema s2;

      create table s1.customer (id integer, customer_name varchar);
      create table s2.customer (id integer, customer_name varchar);
      commit;
      """;

    TestUtil.executeScript(con, tables);

    if (JdbcUtils.hasMinimumServerVersion(con, "9.2"))
    {
      String fullNames =
        """
        create or replace function public.fullname(cust s1.customer)
          returns varchar
        as
        $body$
          select 'Name_1: '||cust.customer_name;
        $body$
        language sql;

        create or replace function public.fullname(cust s2.customer)
          returns varchar
        as
        $body$
          select 'Name_2: '||cust.customer_name;
        $body$
        language sql;
        commit;
        """;

      TestUtil.executeScript(con, fullNames);

      String tableFunc =
        """
        CREATE OR REPLACE FUNCTION table_func(arg1 integer)
          RETURNS TABLE(col1 integer, col2 integer)
          LANGUAGE plpgsql
        AS
        $body$
        BEGIN
          return query select arg1, arg1 * 2;
        END;
        $body$
         VOLATILE
         COST 100
         ROWS 1000;
        """;
      TestUtil.executeScript(con, tableFunc);
    }
    String setof =
      """
      CREATE OR REPLACE FUNCTION fn_get_data(pid integer, title varchar, some_output text)
        RETURNS SETOF record
        LANGUAGE sql
      AS
      $body$
      select 'Arthur', 'Dent';
      $body$
       VOLATILE
       COST 100
       ROWS 1000
      """;
    TestUtil.executeScript(con, setof);

  }

  @AfterAll
  public static void tearDown()
    throws Exception
  {
    PostgresTestUtil.cleanUpTestCase();
  }

  @Test
  public void testSetof()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);

    PostgresProcedureReader reader = new PostgresProcedureReader(con);
    List<ProcedureDefinition> procs = reader.getProcedureList(null, TEST_ID, "fn_get_data");
    assertEquals(1, procs.size());
    ProcedureDefinition def = procs.get(0);
    assertEquals("fn_get_data", def.getProcedureName());
    String source = def.getSource(con).toString();
    String expected =
      "CREATE OR REPLACE FUNCTION " + TEST_ID + ".fn_get_data(pid integer, title character varying, some_output text)\n" +
      "  RETURNS SETOF record\n" +
      "  LANGUAGE sql\n" +
      "AS\n" +
      "$body$\n" +
      "select 'Arthur', 'Dent';\n" +
      "$body$\n" +
      "  VOLATILE\n" +
      "  COST 100\n" +
      "  ROWS 1000;";
//    System.out.println(source);
    assertEquals(expected, source.trim());
  }

  @Test
  public void testTableFunc()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);
    if (!JdbcUtils.hasMinimumServerVersion(con, "9.2")) return;

    PostgresProcedureReader reader = new PostgresProcedureReader(con);
    List<ProcedureDefinition> procs = reader.getProcedureList(null, TEST_ID, "table_func");
    assertEquals(1, procs.size());
    ProcedureDefinition def = procs.get(0);
    assertEquals("table_func", def.getProcedureName());
    assertEquals("table_func(integer)", def.getDisplayName());
    String source = def.getSource(con).toString();
    String expected =
      "CREATE OR REPLACE FUNCTION " + TEST_ID + ".table_func(arg1 integer)\n" +
      "  RETURNS TABLE(col1 integer, col2 integer)\n" +
      "  LANGUAGE plpgsql\n" +
      "AS\n" +
      "$body$\n" +
      "BEGIN\n" +
      "  return query select arg1, arg1 * 2;\n" +
      "END;\n" +
      "$body$\n" +
      "  VOLATILE\n" +
      "  COST 100\n" +
      "  ROWS 1000;";
//    System.out.println("--- expected --- \n" + expected + "\n--- actual ---\n"  + source.trim() + "\n-------");
    assertEquals(expected, source.trim());
  }

  @Test
  public void testCreateProcedure()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);
    if (!JdbcUtils.hasMinimumServerVersion(con, "11")) return;
    String sql =
      "drop procedure if exists do_something cascade;\n" +
      "create procedure do_something(p_one int)\n" +
      "as\n" +
      "$$\n" +
      "begin\n" +
      "  p_one := p_one * 2;\n" +
      "end;\n" +
      "$$\n" +
      "language plpgsql;";
    TestUtil.executeScript(con, sql);
    PostgresProcedureReader reader = new PostgresProcedureReader(con);
    List<ProcedureDefinition> procs = reader.getProcedureList(null, TEST_ID, "do_something");
    assertEquals(1, procs.size());
    ProcedureDefinition def = procs.get(0);
    String source = def.getSource(con).toString();
    String expected =
      "CREATE OR REPLACE PROCEDURE " + TEST_ID + ".do_something(p_one integer)\n" +
      "  LANGUAGE plpgsql\n" +
      "AS\n" +
      "$body$\n" +
      "begin\n" +
      "  p_one := p_one * 2;\n" +
      "end;\n" +
      "$body$\n" +
      ";";
    if (JdbcUtils.hasMinimumServerVersion(con, "14"))
    {
      expected = expected.replace("p_one integer", "IN p_one integer");
    }
    assertEquals(expected, source.trim());
  }

  @Test
  public void testCreateProcedureWithOutParam()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);
    if (!JdbcUtils.hasMinimumServerVersion(con, "14")) return;

    String sql =
      "drop procedure if exists do_something cascade;\n" +
      "create procedure do_something(IN p_one int, OUT p_result integer)\n" +
      "as\n" +
      "$$\n" +
      "begin\n" +
      "  p_result := p_one * 2;\n" +
      "end;\n" +
      "$$\n" +
      "language plpgsql;";
    TestUtil.executeScript(con, sql);
    PostgresProcedureReader reader = new PostgresProcedureReader(con);
    List<ProcedureDefinition> procs = reader.getProcedureList(null, TEST_ID, "do_something");
    assertEquals(1, procs.size());
    ProcedureDefinition def = procs.get(0);
    String source = def.getSource(con).toString();
    String expected =
      "CREATE OR REPLACE PROCEDURE " + TEST_ID + ".do_something(IN p_one integer, OUT p_result integer)\n" +
      "  LANGUAGE plpgsql\n" +
      "AS\n" +
      "$body$\n" +
      "begin\n" +
      "  p_result := p_one * 2;\n" +
      "end;\n" +
      "$body$\n" +
      ";";
//    System.out.println("--- expected --- \n" + expected + "\n--- actual ---\n"  + source.trim() + "\n-------");
    assertEquals(expected, source.trim());
  }

  @Test
  public void testSQLBodyFunction()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);
    if (!JdbcUtils.hasMinimumServerVersion(con, "14")) return;

    String sql =
      "drop function if exists the_answer cascade;\n" +
      "CREATE FUNCTION the_answer() \n" +
      "  RETURNS integer\n" +
      "  LANGUAGE SQL\n" +
      "  IMMUTABLE\n" +
      "  RETURN 42;";

    TestUtil.executeScript(con, sql);
    PostgresProcedureReader reader = new PostgresProcedureReader(con);
    List<ProcedureDefinition> procs = reader.getProcedureList(null, TEST_ID, "the_answer");
    assertEquals(1, procs.size());
    ProcedureDefinition def = procs.get(0);
    String source = def.getSource(con).toString();
    assertFalse(source.contains("$"));
    assertTrue(source.contains("LANGUAGE sql"));
    assertTrue(source.contains("RETURN 42"));
  }

  @Test
  public void testGetAggregateSource()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);

    PostgresProcedureReader reader = new PostgresProcedureReader(con);
    List<ProcedureDefinition> procs = reader.getProcedureList(null, TEST_ID, "array%");
    assertEquals(1, procs.size());
    ProcedureDefinition def = procs.get(0);
    assertEquals("array_accum", def.getProcedureName());
    assertEquals("aggregate", def.getDbmsProcType());
    assertEquals("array_accum(integer)", def.getDisplayName());
    String source = def.getSource(con).toString();
    String expected =
      "CREATE AGGREGATE array_accum(integer)\n" +
      "(\n"+
      "  sfunc = array_append,\n" +
      "  stype = integer[],\n" +
      "  initcond = '{}'\n" +
      ");";
//    System.out.println("--- expected --- \n" + expected + "\n--- actual ---\n"  + source.trim() + "\n-------");
    assertEquals(expected, source.trim());
    GenericObjectDropper dropper = new GenericObjectDropper();
    dropper.setConnection(con);
    String drop = dropper.getDropForObject(def).toString();
//    System.out.println(drop);
    assertEquals("DROP AGGREGATE procreadertest.array_accum(integer);", drop);
  }

  @Test
  public void testOverloaded()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);

    PostgresProcedureReader reader = new PostgresProcedureReader(con);
    List<ProcedureDefinition> procs = reader.getProcedureList(null, TEST_ID, "fn_answer%");
    assertEquals(3, procs.size());

    ProcedureDefinition f1 = procs.get(0);
    String source1 = f1.getSource(con).toString();
    DataStore cols1 = reader.getProcedureColumns(f1);
    assertEquals("fn_answer()", f1.getDisplayName());
    assertTrue(source1.contains("RETURN 42;"));
    assertEquals(1, cols1.getRowCount()); // the result is returned a one column
    String type = cols1.getValueAsString(0, ProcedureReader.COLUMN_IDX_PROC_COLUMNS_RESULT_TYPE);
    assertEquals("RETURN", type);

    ProcedureDefinition f2 = procs.get(1);
    String source2 = f2.getSource(con).toString();
    DataStore cols2 = reader.getProcedureColumns(f2);
    assertEquals("fn_answer(integer)", f2.getDisplayName());
    assertTrue(source2.contains("RETURN 42 * boost;"));
    assertEquals(2, cols2.getRowCount()); // one parameter column plus the result column
    // row 0 is the result "column", so the actual column should be in row 1
    String name= cols2.getValueAsString(1, ProcedureReader.COLUMN_IDX_PROC_COLUMNS_COL_NAME);
    assertEquals("boost", name);
  }

  @Test
  public void testFindProcDef()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);

    PostgresProcedureReader reader = new PostgresProcedureReader(con);


    List<ProcedureDefinition> procs = reader.getProcedureList(null, TEST_ID, "fn_answer%");
    assertEquals(3, procs.size());

    ProcedureDefinition toFind = procs.get(0);
    ProcedureDefinition found = reader.findProcedureDefinition(toFind);
    assertNotNull(found);
    assertEquals(toFind.getObjectNameForDrop(con), found.getObjectNameForDrop(con));

    toFind = procs.get(1);
    found = reader.findProcedureDefinition(toFind);
    assertNotNull(found);
    assertEquals(toFind.getObjectNameForDrop(con), found.getObjectNameForDrop(con));

    toFind = procs.get(2);
    found = reader.findProcedureDefinition(toFind);
    assertNotNull(found);
    assertEquals(toFind.getObjectNameForDrop(con), found.getObjectNameForDrop(con));
  }

  @Test
  public void testQualifiedParams()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);
    if (!JdbcUtils.hasMinimumServerVersion(con, "9.2")) return;

    PostgresProcedureReader reader = new PostgresProcedureReader(con);
    List<ProcedureDefinition> procs = reader.getProcedureList(null, "public", "fullname%");
    assertEquals(2, procs.size());

    ProcedureDefinition def1 = procs.get(0);
    String source1 = def1.getSource(con).toString();
    assertTrue(source1.contains("'Name_1: '"));

    ProcedureDefinition def2 = procs.get(1);
    String source2 = def2.getSource(con).toString();
    assertTrue(source2.contains("'Name_2: '"));
  }

  @Test
  public void testProcSource()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);

    TestUtil.executeScript(con,
      "create schema foo;\n" +
      "create function foo.bar(p_in integer) returns integer as $$ select 42; $$ language sql;\n" +
      "comment on function foo.bar(integer) is 'Some smart comment'; \n"  +
      "commit;");

    TableIdentifier object = new TableIdentifier("foo.bar(integer)", con);
    object.adjustCase(con);

    ProcedureDefinition def = new ProcedureDefinition(object.getCatalog(), object.getSchema(), object.getObjectName(), RoutineType.function);
    String sql = def.getSource(con).toString();
//    System.out.println(sql);
    assertTrue(sql.contains("FUNCTION foo.bar(p_in integer)"));
    assertTrue(sql.contains("COMMENT ON FUNCTION foo.bar"));
  }
}
