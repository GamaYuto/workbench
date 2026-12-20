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

import java.sql.ResultSet;
import java.sql.Statement;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.OracleDbTest;

import workbench.db.JdbcUtils;
import workbench.db.WbConnection;

import workbench.storage.DataStore;

import workbench.sql.DelimiterDefinition;
import workbench.sql.StatementRunner;
import workbench.sql.StatementRunnerResult;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@OracleDbTest
public class OracleResultProcessorTest
  extends WbTestCase
{

  public OracleResultProcessorTest()
  {
    super("OracleResultProcessorTest");
  }

  @AfterAll
  public static void tearDown()
    throws Exception
  {
    OracleTestUtil.cleanUpTestCase();
  }

  @Test
  public void testImplicitResults()
    throws Exception
  {
    OracleTestUtil.initTestCase();
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con, "Oracle not available");
    if (!JdbcUtils.hasMinimumServerVersion(con, "12.0")) return;

    Statement stmt = null;
    ResultSet rs = null;

    String sql =
      """
      declare
        c1 SYS_REFCURSOR;
        c2 SYS_REFCURSOR;
      BEGIN
        OPEN c1 FOR
        select 42 as id, 'Arthur' as name from dual;
        DBMS_SQL.RETURN_RESULT(c1);

        OPEN c2 FOR
        select 24 as id, 'Zaphod' as first_name, 'Beeblebrox' as last_name from dual;
        DBMS_SQL.RETURN_RESULT(c2);
      END;
      """;


    try
    {
      stmt = con.createStatement();

      StatementRunner runner = new StatementRunner();
      runner.setConnection(con);
      StatementRunnerResult result = runner.runStatement(sql);
      assertTrue(result.isSuccess());
      assertEquals(2, result.getDataStores().size());
      DataStore ds = result.getDataStores().get(0);
      assertEquals(2, ds.getColumnCount());
      assertEquals(1, ds.getRowCount());
      assertEquals(42, ds.getValueAsInt(0, 0, -1));
      assertEquals("Arthur", ds.getValueAsString(0, 1));

      ds = result.getDataStores().get(1);
      assertEquals(3, ds.getColumnCount());
      assertEquals(1, ds.getRowCount());
      assertEquals(24, ds.getValueAsInt(0, 0, -1));
      assertEquals("Zaphod", ds.getValueAsString(0, 1));
      assertEquals("Beeblebrox", ds.getValueAsString(0, 2));
    }
    finally
    {
      JdbcUtils.closeAll(rs, stmt);
    }
  }

  @Test
  public void testEmbeddedResult()
    throws Exception
  {
    OracleTestUtil.initTestCase();
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con, "Oracle not available");

    String sql =
      """
      create or replace function get_numbers(p_start number, p_end number)
          return sys_refcursor
      as
          l_stmt   varchar2(32767);
          l_col    integer := 0;
          l_result sys_refcursor;
      begin
          l_stmt := 'select ';
          for idx in p_start..p_end loop
              if l_col > 0 then
                l_stmt := l_stmt || ', ';
              end if;
              l_stmt := l_stmt || to_char(p_start + l_col);
              l_col := l_col + 1;
              l_stmt := l_stmt || ' as col_' || to_char(l_col);
          end loop;
          l_stmt := l_stmt || ' from dual';
          open l_result for l_stmt;
          return l_result;
      end;
      /
      """;
    TestUtil.executeScript(con, sql, DelimiterDefinition.DEFAULT_ORA_DELIMITER);

    Statement stmt = null;
    ResultSet rs = null;

    try
    {
      stmt = con.createStatement();

      StatementRunner runner = new StatementRunner();
      runner.setConnection(con);
      StatementRunnerResult result = runner.runStatement("select get_numbers(1,5) from dual");
      assertTrue(result.isSuccess());
      assertEquals(1, result.getDataStores().size());
      DataStore ds = result.getDataStores().get(0);
      assertEquals(5, ds.getColumnCount());

      for (int i=0; i < 5; i++)
      {
        assertEquals("COL_" + (i + 1), ds.getColumnName(i));
      }
    }
    finally
    {
      TestUtil.executeScript(con, "drop function get_numbers");
      JdbcUtils.closeAll(rs, stmt);
    }
  }

}
