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

import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.OracleDbTest;
import workbench.resource.Settings;

import workbench.db.ProcedureDefinition;
import workbench.db.ProcedureReader;
import workbench.db.WbConnection;

import workbench.storage.DataStore;

import workbench.sql.DelimiterDefinition;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@OracleDbTest
public class OracleProcedureReaderTest
  extends WbTestCase
{
  private static final String TEST_ID = "oraprocreader";

  public OracleProcedureReaderTest()
  {
    super(TEST_ID);
  }

  @BeforeAll
  public static void setUp()
    throws Exception
  {
    OracleTestUtil.initTestCase();
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con, "Oracle not available");

    String sql =
      """
      create table some_info (id integer primary key, some_number number(14,3))
      /
      CREATE OR REPLACE PROCEDURE DATA_TYPE_TEST (some_value some_info.some_number%type )
      IS
      BEGIN
       NULL;
      END DATA_TYPE_TEST;
      /
      """;
    TestUtil.executeScript(con, sql, DelimiterDefinition.DEFAULT_ORA_DELIMITER);

    sql =
      """
      CREATE OR REPLACE FUNCTION my_func
      RETURN integer
      IS
      BEGIN
       return 42;
      END my_func;
      /
      """;
    TestUtil.executeScript(con, sql, DelimiterDefinition.DEFAULT_ORA_DELIMITER);

    sql =
      """
      CREATE PACKAGE proc_pckg
      AS
        PROCEDURE process_pkg_data(some_value out number, some_id in number);
        FUNCTION get_answer RETURN INTEGER;
      END proc_pckg;
      /

      CREATE PACKAGE BODY proc_pckg
      AS
        PROCEDURE process_pkg_data(some_value out number, some_id in number)
        IS
        BEGIN
          some_value := some_id * 2;
        END process_pkg_data;

        FUNCTION get_answer
          RETURN INTEGER
        IS
        BEGIN
          return 42;
        END get_answer;
      END proc_pckg;
      /
      """;
    TestUtil.executeScript(con, sql, DelimiterDefinition.DEFAULT_ORA_DELIMITER);
  }

  @AfterAll
  public static void tearDown()
    throws Exception
  {
    OracleTestUtil.cleanUpTestCase();
  }

  @Test
  public void testExists()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    if (con == null) return;

    OracleProcedureReader reader = (OracleProcedureReader)con.getMetadata().getProcedureReader();
    assertTrue(reader.packageExists(OracleTestUtil.SCHEMA_NAME, "PROC_PCKG"));
    assertFalse(reader.packageExists(OracleTestUtil.SCHEMA_NAME, "FOOBAR"));
  }

  @Test
  public void testColumnTypes()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    if (con == null) return;

    List<ProcedureDefinition> procs = con.getMetadata().getProcedureReader().getProcedureList(null, OracleTestUtil.SCHEMA_NAME, "DATA_TYPE_TEST");
    assertEquals(1, procs.size());
    ProcedureDefinition proc = procs.get(0);
    assertFalse(proc.isFunction());

    DataStore cols = con.getMetadata().getProcedureReader().getProcedureColumns(proc);
    assertEquals(1, cols.getRowCount());
    String colname = cols.getValueAsString(0, ProcedureReader.COLUMN_IDX_PROC_COLUMNS_COL_NAME);
    assertEquals("SOME_VALUE", colname);
    String datatype = cols.getValueAsString(0, ProcedureReader.COLUMN_IDX_PROC_COLUMNS_DATA_TYPE);
    assertEquals("NUMBER(14,3)", datatype);
  }

  @Test
  public void testGetTableFunctions()
    throws Exception
  {
    String sql =
      """
      create type number_row as object
      (
        id number
      );
      /
      CREATE TYPE number_tab IS TABLE OF number_row;
      /
      CREATE OR REPLACE FUNCTION generate_p(p_rows IN NUMBER)
         RETURN number_tab
         PIPELINED
      AS
      BEGIN
        FOR i IN 1 .. p_rows LOOP
          pipe row (number_row(i));
        END LOOP;
      END;
      /
      CREATE OR REPLACE FUNCTION generate_t(p_rows IN NUMBER)
         RETURN number_tab
      AS
        l_tab  number_tab := number_tab();
      BEGIN
        FOR i IN 1 .. p_rows LOOP
          l_tab.extend;
          l_tab(l_tab.last) := number_row(i);
        END LOOP;
        RETURN l_tab;
      END;
      /
      """;

    WbConnection con = OracleTestUtil.getOracleConnection();
    if (con == null) return;
    TestUtil.executeScript(con, sql, DelimiterDefinition.DEFAULT_ORA_DELIMITER, true);

    try
    {
      List<ProcedureDefinition> functions = con.getMetadata().getProcedureReader().getTableFunctions(null, OracleTestUtil.SCHEMA_NAME, "GEN%");
      assertEquals(2, functions.size());
      System.setProperty("workbench.db.oracle.prefer_user_catalog_tables", "false");
      functions = con.getMetadata().getProcedureReader().getTableFunctions(null, OracleTestUtil.SCHEMA_NAME, "GEN%");
      assertEquals(2, functions.size());
    }
    finally
    {
      System.setProperty("workbench.db.oracle.prefer_user_catalog_tables", "true");
    }
  }

  @Test
  public void testPackagedFunctions()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    if (con == null) return;

    List<ProcedureDefinition> procs = con.getMetadata().getProcedureReader().getProcedureList(null, OracleTestUtil.SCHEMA_NAME, "PROCESS_PKG_DATA");
    assertEquals(1, procs.size());
    ProcedureDefinition proc = procs.get(0);
    assertFalse(proc.isFunction());

    DataStore cols = con.getMetadata().getProcedureReader().getProcedureColumns(proc);
    assertEquals(2, cols.getRowCount());
    String colname = cols.getValueAsString(0, ProcedureReader.COLUMN_IDX_PROC_COLUMNS_COL_NAME);
    assertEquals("SOME_VALUE", colname);
    String inout = cols.getValueAsString(0, ProcedureReader.COLUMN_IDX_PROC_COLUMNS_RESULT_TYPE);
    assertEquals("OUT", inout);
    colname = cols.getValueAsString(1, ProcedureReader.COLUMN_IDX_PROC_COLUMNS_COL_NAME);
    assertEquals("SOME_ID", colname);
    inout = cols.getValueAsString(1, ProcedureReader.COLUMN_IDX_PROC_COLUMNS_RESULT_TYPE);
    assertEquals("IN", inout);

    procs = con.getMetadata().getProcedureReader().getProcedureList(null, OracleTestUtil.SCHEMA_NAME, "GET_ANSWER");
    assertEquals(1, procs.size());
    proc = procs.get(0);
    assertTrue(proc.isFunction());
    cols = con.getMetadata().getProcedureReader().getProcedureColumns(proc);
    assertEquals(1, cols.getRowCount());
  }

  @Test
  public void testInvalidProcedure()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    if (con == null) return;

    String sql =
      "CREATE OR REPLACE FUNCTION my_invalid \n" +
      "RETURN integer \n" +
      "IS \n" +
      "BEGIN \n" +
      " return 42 \n" +  // this error is intended to generate an invalid procedure
      "END my_invalid; \n" +
      "/\n";
    TestUtil.executeScript(con, sql, DelimiterDefinition.DEFAULT_ORA_DELIMITER);

    Settings.getInstance().setProperty("workbench.db.oracle.procedures.custom_sql", true);
    DataStore ds = con.getMetadata().getProcedureReader().getProcedures(null, OracleTestUtil.SCHEMA_NAME, "MY_INVALID");
    assertEquals(1, ds.getRowCount());
    String procName1 = ds.getValueAsString(0, ProcedureReader.COLUMN_IDX_PROC_LIST_NAME);
    assertEquals("MY_INVALID", procName1);

    String status = ds.getValueAsString(0, OracleProcedureReader.COLUMN_IDX_PROC_LIST_ORA_STATUS);
    assertEquals("INVALID", status);

    sql =
      "CREATE PACKAGE proc_pckg2  \n" +
      "AS  \n" +
      "  PROCEDURE process_pkg_data2(some_value out number, some_id in number); \n" +
      "  FUNCTION get_answer2 RETURN INTEGER; \n" +
      "END proc_pckg2;  \n" +
      "/ \n" +
      " \n" +
      "CREATE PACKAGE BODY proc_pckg2 \n" +
      "AS \n" +
      "  PROCEDURE process_pkg_data2(some_value out number, some_id in number) \n" +
      "  IS  \n" +
      "  BEGIN  \n" +
      "    some_value = some_id * 2;   \n" + // force an invalid procedure
      "  END process_pkg_data2;   \n" +
      " \n" +
      "  FUNCTION get_answer2 \n" +
      "    RETURN INTEGER \n" +
      "  IS \n" +
      "  BEGIN \n" +
      "    return 42; \n" +
      "  END get_answer2;\n" +
      "END proc_pckg2; \n" +
      "/";
    TestUtil.executeScript(con, sql, DelimiterDefinition.DEFAULT_ORA_DELIMITER);

    DataStore ds2 = con.getMetadata().getProcedureReader().getProcedures(null, OracleTestUtil.SCHEMA_NAME, "PROCESS_PKG_DATA2");

    assertEquals(1, ds2.getRowCount());
    String procName2 = ds2.getValueAsString(0, ProcedureReader.COLUMN_IDX_PROC_LIST_NAME);
    assertEquals("PROCESS_PKG_DATA2", procName2);
    String status2 = ds2.getValueAsString(0, OracleProcedureReader.COLUMN_IDX_PROC_LIST_ORA_STATUS);
    assertEquals("INVALID", status2);
  }

  @Test
  public void testOverloaded()
    throws Exception
  {
    String sql =
      """
      create or replace package overload_test
      AS
        PROCEDURE proc_1(id1 integer);
        PROCEDURE proc_1(id1 integer, id2 integer);
      END overload_test;
      /

      create or replace package body overload_test
      AS
        procedure proc_1(id1 integer)
        IS
         l_result integer;
        BEGIN
          l_result := id1 * 10;
        END;

        procedure proc_1(id1 integer, id2 integer)
        IS
         l_result integer;
        BEGIN
          l_result := id1 * id2;
        END;
      END overload_test;
      /
      """;

    WbConnection con = OracleTestUtil.getOracleConnection();
    if (con == null) return;

    Settings.getInstance().setProperty("workbench.db.oracle.procedures.custom_sql", true);

    TestUtil.executeScript(con, sql, DelimiterDefinition.DEFAULT_ORA_DELIMITER);

    List<ProcedureDefinition> procs = con.getMetadata().getProcedureReader().getProcedureList("OVERLOAD_TEST", OracleTestUtil.SCHEMA_NAME, "%");
    assertEquals(2, procs.size());

    DataStore cols1 = con.getMetadata().getProcedureReader().getProcedureColumns(procs.get(0));
    assertEquals(1, cols1.getRowCount());

    DataStore cols2 = con.getMetadata().getProcedureReader().getProcedureColumns(procs.get(1));
    assertEquals(2, cols2.getRowCount());
  }
}
