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
package workbench.dbms.firebird;

import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.FirebirdDbTest;

import workbench.db.ProcedureDefinition;
import workbench.db.ProcedureReader;
import workbench.db.RoutineType;
import workbench.db.WbConnection;

import workbench.storage.DataStore;

import workbench.sql.DelimiterDefinition;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@FirebirdDbTest
public class FirebirdProcedureReaderTest
  extends WbTestCase
{

  public FirebirdProcedureReaderTest()
  {
    super("FirebirdProcedureReaderTest");
  }

  @BeforeAll
  public static void setUp()
    throws Exception
  {
    FirebirdTestUtil.initTestCase();
    WbConnection con = FirebirdTestUtil.getFirebirdConnection();
    if (con == null) return;

    con.setAutoCommit(true);
    String sql =
      "CREATE PROCEDURE aaa_answer(a integer) \n" +
      "RETURNS (the_answer integer)  \n" +
      "AS\n" +
      "BEGIN \n" +
      "  the_answer = 42; \n" +
      "END;  \n" +
      "/\n" +
      "create procedure bbb_multiple(x integer, y integer) returns (a integer, b integer) \n" +
      "as\n" +
      "begin \n" +
      "  a = x * 42;\n" +
      "  b = y * 24;\n" +
      "end; \n" +
      "/\n" +
      "";

    TestUtil.executeScript(con, sql, DelimiterDefinition.DEFAULT_ORA_DELIMITER);
    con.setAutoCommit(false);
  }

  @AfterAll
  public static void tearDown()
    throws Exception
  {
    FirebirdTestUtil.cleanUpTestCase();
    WbConnection con = FirebirdTestUtil.getFirebirdConnection();
    if (con == null) return;

    con.setAutoCommit(true);
    TestUtil.executeScript(con,
      "drop procedure aaa_answer;\n" +
      "drop procedure bbb_multiple;");
  }

  @Test
  public void testGetProcedureHeader()
    throws Exception
  {
    WbConnection con = FirebirdTestUtil.getFirebirdConnection();
    assertNotNull(con);

    ProcedureReader reader = con.getMetadata().getProcedureReader();
    assertTrue(reader instanceof FirebirdProcedureReader);

    List<ProcedureDefinition> procs = reader.getProcedureList(null, null, null);
    assertTrue(procs.size() >= 2); // tolerate internal procedures being returned
    ProcedureDefinition proc = procs.get(0);
    assertEquals("AAA_ANSWER", proc.getProcedureName());
    DataStore cols = reader.getProcedureColumns(proc);

    assertEquals(2, cols.getRowCount()); // one input parameter, one output parameter

    String colName = cols.getValueAsString(0, ProcedureReader.COLUMN_IDX_PROC_COLUMNS_COL_NAME);
    assertEquals("THE_ANSWER", colName);
    String type = cols.getValueAsString(0, ProcedureReader.COLUMN_IDX_PROC_COLUMNS_RESULT_TYPE);
    assertEquals("OUT", type);

    colName = cols.getValueAsString(1, ProcedureReader.COLUMN_IDX_PROC_COLUMNS_COL_NAME);
    assertEquals("A", colName);
    type = cols.getValueAsString(1, ProcedureReader.COLUMN_IDX_PROC_COLUMNS_RESULT_TYPE);
    assertEquals("IN", type);

    String sql = proc.getSource(con).toString();
//    System.out.println(sql);
    assertTrue(sql.startsWith("CREATE OR ALTER PROCEDURE AAA_ANSWER (A INTEGER)"));
    assertTrue(sql.contains("THE_ANSWER INTEGER"));
    assertTrue(sql.contains("the_answer = 42;"));
  }

  @Test
  public void testMultipleOut()
    throws Exception
  {
    WbConnection con = FirebirdTestUtil.getFirebirdConnection();
    assertNotNull(con);

    ProcedureReader reader = con.getMetadata().getProcedureReader();
    assertTrue(reader instanceof FirebirdProcedureReader);

    List<ProcedureDefinition> procs = reader.getProcedureList(null, null, null);
    assertTrue(procs.size() >= 2); // tolerate internal procedures being returned
    ProcedureDefinition proc = procs.get(1);
    assertEquals("BBB_MULTIPLE", proc.getProcedureName());
    assertEquals(RoutineType.procedure, proc.getRoutineType());
    DataStore cols = reader.getProcedureColumns(proc);

    assertEquals(4, cols.getRowCount()); // two input parameter, two output parameter

    String colName = cols.getValueAsString(0, ProcedureReader.COLUMN_IDX_PROC_COLUMNS_COL_NAME);
    assertEquals("A", colName);

    colName = cols.getValueAsString(1, ProcedureReader.COLUMN_IDX_PROC_COLUMNS_COL_NAME);
    assertEquals("B", colName);

    String sql = proc.getSource(con).toString();
//    System.out.println(sql);
    assertTrue(sql.startsWith(
      "CREATE OR ALTER PROCEDURE BBB_MULTIPLE (X INTEGER, Y INTEGER)\n" +
      "  RETURNS (A INTEGER, B INTEGER)"));
  }
}
