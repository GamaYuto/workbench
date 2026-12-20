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

import workbench.db.DbObjectFinder;
import workbench.db.ProcedureDefinition;
import workbench.db.ProcedureReader;
import workbench.db.RoutineType;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import workbench.sql.DelimiterDefinition;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@OracleDbTest
public class OracleObjectCompilerTest
  extends WbTestCase
{
  private static final String TEST_ID = "oracompiler";

  public OracleObjectCompilerTest()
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
      CREATE OR REPLACE FUNCTION aaa_get_answer
       RETURN INTEGER
      IS
      BEGIN
         return 42;
      END;
      /
      """;
    TestUtil.executeScript(con, sql, DelimiterDefinition.DEFAULT_ORA_DELIMITER);

    String declaration =
      """
      CREATE OR REPLACE PACKAGE emp_mgmt AS
         FUNCTION create_dept(department_id NUMBER, location_id NUMBER)
            RETURN NUMBER;
         FUNCTION hire (last_name VARCHAR2, job_id VARCHAR2, manager_id NUMBER, salary NUMBER, commission_pct NUMBER, department_id NUMBER) RETURN NUMBER;
          PROCEDURE remove_emp(employee_id NUMBER);
      END emp_mgmt;
      /
      """;
    TestUtil.executeScript(con, declaration, DelimiterDefinition.DEFAULT_ORA_DELIMITER);

    String body =
      """
      CREATE OR REPLACE PACKAGE BODY emp_mgmt AS

        FUNCTION hire (last_name VARCHAR2, job_id VARCHAR2, manager_id NUMBER, salary NUMBER, commission_pct NUMBER, department_id NUMBER)
           RETURN NUMBER
        IS
          new_empno NUMBER;
        BEGIN
           RETURN(1);
        END;

        FUNCTION create_dept(department_id NUMBER, location_id NUMBER)
           RETURN NUMBER IS
              new_deptno NUMBER;
           BEGIN
              RETURN(2);
           END;

        PROCEDURE remove_emp (employee_id NUMBER) IS
           BEGIN
             NULL;
           END;
      END emp_mgmt;
      /
      """;
    TestUtil.executeScript(con, body, DelimiterDefinition.DEFAULT_ORA_DELIMITER);

    sql =
      """
      create table person (id integer primary key, first_name varchar(100), last_name varchar(100), check (id > 0));
      create view v_person (id, full_name) as select id, first_name || ' ' || last_name from person;
      create materialized view mv_person as select * from person;
      """;
    TestUtil.executeScript(con, sql);
  }

  @AfterAll
  public static void tearDown()
    throws Exception
  {
    OracleTestUtil.cleanUpTestCase();
  }

  @Test
  public void testCompileProcedure()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    if (con == null) return;

    ProcedureReader reader = con.getMetadata().getProcedureReader();
    List<ProcedureDefinition> procs = reader.getProcedureList(null, OracleTestUtil.SCHEMA_NAME, "%");
    assertEquals(4, procs.size());

    ProcedureDefinition get = procs.get(0);
    assertEquals("AAA_GET_ANSWER", get.getProcedureName());

    assertTrue(OracleObjectCompiler.canCompile(get));

    OracleObjectCompiler compiler = new OracleObjectCompiler(con);
    String sql = compiler.createCompileStatement(get);
    assertEquals("ALTER FUNCTION WBJUNIT.AAA_GET_ANSWER COMPILE", sql);
    String msg = compiler.compileObject(get);
    assertNull(msg);

    ProcedureDefinition pkgFunc = procs.get(1);
    sql = compiler.createCompileStatement(pkgFunc);
    msg = compiler.compileObject(pkgFunc);
    assertNull(msg);

    TestUtil.executeScript(con, "create procedure nocando as begin null end;");
    ProcedureDefinition proc = reader.findProcedureByName(new ProcedureDefinition(null, OracleTestUtil.SCHEMA_NAME, "NOCANDO", RoutineType.procedure));
    msg = compiler.compileObject(proc);
    assertNotNull(msg);
    assertTrue(msg.contains("PLS-00103"));
  }

  @Test
  public void testCompileView()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    if (con == null) return;
    DbObjectFinder finder = new DbObjectFinder(con);
    OracleObjectCompiler compiler = new OracleObjectCompiler(con);
    TableIdentifier tbl = finder.findObject(new TableIdentifier("V_PERSON"));
    assertTrue(OracleObjectCompiler.canCompile(tbl));
    String error = compiler.compileObject(tbl);
    assertNull(error);

    TableIdentifier mv = finder.findObject(new TableIdentifier("MV_PERSON"));
    assertTrue(OracleObjectCompiler.canCompile(mv));
    error = compiler.compileObject(mv);
    assertNull(error);
  }
}
