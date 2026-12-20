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
package workbench.db.explain;

import java.sql.SQLException;

import workbench.TestUtil;
import workbench.WbTestCase;

import workbench.db.WbConnection;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ExplainRunnerTest
  extends WbTestCase
{
  public ExplainRunnerTest()
  {
    super("ExplainRunnerTest");
  }

  @Test
  public void testBuildExplainSql()
  {
    assertEquals("EXPLAIN (FORMAT JSON) select * from foo", ExplainRunner.buildExplainSql("select * from foo", false));
    assertEquals("EXPLAIN (FORMAT JSON) select * from foo", ExplainRunner.buildExplainSql("  select * from foo ;  \n", false));
    assertEquals("EXPLAIN (ANALYZE, BUFFERS, FORMAT JSON) select 1", ExplainRunner.buildExplainSql("select 1;", true));
  }

  @Test
  public void testIsExplainable()
  {
    assertTrue(ExplainRunner.isExplainable("select * from foo"));
    assertTrue(ExplainRunner.isExplainable("  SELECT 1"));
    assertTrue(ExplainRunner.isExplainable("-- a comment\nselect 1"));
    assertTrue(ExplainRunner.isExplainable("with x as (select 1) select * from x"));
    assertTrue(ExplainRunner.isExplainable("(select 1) union (select 2)"));
    assertTrue(ExplainRunner.isExplainable("update foo set a = 1"));
    assertTrue(ExplainRunner.isExplainable("delete from foo"));
    assertTrue(ExplainRunner.isExplainable("insert into foo values (1)"));

    assertFalse(ExplainRunner.isExplainable(null));
    assertFalse(ExplainRunner.isExplainable("   "));
    assertFalse(ExplainRunner.isExplainable("commit"));
    assertFalse(ExplainRunner.isExplainable("drop table foo"));
    assertFalse(ExplainRunner.isExplainable("set search_path to foo"));
    assertFalse(ExplainRunner.isExplainable("explain select 1"));
  }

  @Test
  public void testIsSafeToAnalyze()
  {
    assertTrue(ExplainRunner.isSafeToAnalyze("select * from foo where id in (1,2,3)"));
    assertTrue(ExplainRunner.isSafeToAnalyze("with x as (select 1) select * from x"));
    assertTrue(ExplainRunner.isSafeToAnalyze("(select 1) union (select 2)"));
    assertTrue(ExplainRunner.isSafeToAnalyze("select update_time, delete_flag from foo"));
    // words inside literals, identifiers and comments are not code
    assertTrue(ExplainRunner.isSafeToAnalyze("select 'delete from foo', \"insert\" from bar -- update it\n where 1 = 1"));
    assertTrue(ExplainRunner.isSafeToAnalyze("select 'it''s an insert' from foo"));
    assertTrue(ExplainRunner.isSafeToAnalyze("select /* delete */ 1"));
    assertTrue(ExplainRunner.isSafeToAnalyze("select $$update$$, $tag$ delete $tag$ from foo"));

    assertFalse(ExplainRunner.isSafeToAnalyze("update foo set a = 1"));
    assertFalse(ExplainRunner.isSafeToAnalyze("delete from foo"));
    assertFalse(ExplainRunner.isSafeToAnalyze("insert into foo values (1)"));
    assertFalse(ExplainRunner.isSafeToAnalyze("select * into newtable from foo"));
    assertFalse(ExplainRunner.isSafeToAnalyze("with d as (delete from foo returning *) select * from d"));
    assertFalse(ExplainRunner.isSafeToAnalyze("with u as (UPDATE foo set a = 1 returning *) select * from u"));
    assertFalse(ExplainRunner.isSafeToAnalyze("select 1; delete from foo"));
    assertFalse(ExplainRunner.isSafeToAnalyze("create table foo as select 1"));
    assertFalse(ExplainRunner.isSafeToAnalyze(null));
    assertFalse(ExplainRunner.isSafeToAnalyze(""));
  }

  @Test
  public void testRemoveLiteralsAndComments()
  {
    String cleaned = ExplainRunner.removeLiteralsAndComments("select 'a' \"b\" from foo -- comment\n/* more */ where x = 1");
    assertEquals("select from foo where x = 1", cleaned.trim().replaceAll("\\s+", " "));
    // unterminated literals and comments swallow the rest
    assertFalse(ExplainRunner.removeLiteralsAndComments("select 'abc delete").contains("delete"));
    assertFalse(ExplainRunner.removeLiteralsAndComments("select /* delete").contains("delete"));
    // parameters are no dollar quotes
    assertTrue(ExplainRunner.removeLiteralsAndComments("select * from foo where a = $1 and b = $2").contains("$2"));
  }

  @Test
  public void testIsSupported()
    throws Exception
  {
    assertFalse(ExplainRunner.isSupported(null));
    TestUtil util = getTestUtil();
    WbConnection conn = util.getConnection("explain_support");
    try
    {
      // H2 is not supported
      assertFalse(ExplainRunner.isSupported(conn));
      ExplainRunner runner = new ExplainRunner();
      assertThrows(SQLException.class, () -> runner.explain(conn, "select 1", false));
    }
    finally
    {
      conn.disconnect();
    }
  }

  @Test
  public void testReadPlanText()
    throws Exception
  {
    TestUtil util = getTestUtil();
    WbConnection conn = util.getConnection("explain_read");
    try
    {
      ExplainRunner runner = new ExplainRunner();
      String json = "[{\"Plan\": {\"Node Type\": \"Result\", \"Total Cost\": 0.01}}]";
      String text = runner.readPlanText(conn.getSqlConnection(), "select '" + json + "' as \"QUERY PLAN\"");
      assertEquals(json, text);
      ExplainPlan plan = PostgresPlanParser.parse(text);
      assertEquals("Result", plan.getRoot().getNodeType());

      // several rows are concatenated (the text formats of other servers)
      text = runner.readPlanText(conn.getSqlConnection(), "select 'a' from (values (1), (2)) as t(x)");
      assertEquals("a\na", text);

      assertThrows(SQLException.class, () -> runner.readPlanText(conn.getSqlConnection(), "select 1 where 1 = 0"));
      assertThrows(SQLException.class, () -> runner.readPlanText(conn.getSqlConnection(), "select * from this_table_does_not_exist"));
    }
    finally
    {
      conn.disconnect();
    }
  }
}
