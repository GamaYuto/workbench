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
package workbench.gui.completion;

import java.util.List;

import workbench.WbTestCase;

import workbench.util.CollectionUtil;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class PostgresExplainAnalyzerTest
  extends WbTestCase
{

  public PostgresExplainAnalyzerTest()
  {
    super("PostgresExplainAnalyzerTest");
  }

  @Test
  public void testGetExplainedStatement()
  {
    String sql = "explain verbose select * from person;";
    PostgresExplainAnalyzer explain = new PostgresExplainAnalyzer(null, sql, 2);
    assertEquals("explain verbose", explain.getExplainSql());
    assertEquals("select * from person;", explain.getExplainedStatement().trim());
  }

  @Test
  public void test9xOptions()
  {
    String sql = "explain ( ) select * from person;";
    PostgresExplainAnalyzer explain = new PostgresExplainAnalyzer(null, sql, 9);
    explain.checkContext();
    List options = explain.getData();
    assertNotNull(options);
    List<String> expectedOptions = CollectionUtil.arrayList("analyze", "verbose", "format", "buffers", "costs");
    for (String option : expectedOptions)
    {
      assertTrue(options.contains(option));
    }

    sql = "explain (analyze true, ) select * from person;";
    explain = new PostgresExplainAnalyzer(null, sql, 22);
    explain.checkContext();
    options = explain.getData();
    assertNotNull(options);
    expectedOptions = CollectionUtil.arrayList("verbose", "format", "buffers", "costs");
    for (String option : expectedOptions)
    {
      assertTrue(options.contains(option));
    }

    sql = "explain (analyze true, buffers true) select * from person;";
    explain = new PostgresExplainAnalyzer(null, sql, 22);
    explain.checkContext();
    options = explain.getData();
    assertNotNull(options);
    expectedOptions = CollectionUtil.arrayList("verbose", "format", "costs");
    for (String option : expectedOptions)
    {
      assertTrue(options.contains(option));
    }

    sql = "explain (analyze , buffers true) select * from person;";
    explain = new PostgresExplainAnalyzer(null, sql, 17);
    explain.checkContext();
    options = explain.getData();
    assertNotNull(options);
    expectedOptions = CollectionUtil.arrayList("false", "true");
    for (String option : expectedOptions)
    {
      assertTrue(options.contains(option));
    }

    sql = "explain (analyze , buffers true, ) select * from person;";
    explain = new PostgresExplainAnalyzer(null, sql, 32);
    explain.checkContext();
    options = explain.getData();
    assertNotNull(options);
    expectedOptions = CollectionUtil.arrayList("verbose", "format", "costs");
    for (String option : expectedOptions)
    {
      assertTrue(options.contains(option));
    }
  }

  @Test
  public void test8xOptions()
  {
    String sql = "explain verbose select * from person;";
    PostgresExplainAnalyzer explain = new PostgresExplainAnalyzer(null, sql, 8);
    explain.checkContext();
    List options = explain.getData();
    assertNotNull(options);
    assertEquals(1, options.size());
    assertEquals("analyze", options.get(0));

    sql = "explain select * from person;";
    explain = new PostgresExplainAnalyzer(null, sql, 8);
    explain.checkContext();
    options = explain.getData();
    assertNotNull(options);
    assertEquals(1, options.size());
    assertEquals("analyze", options.get(0));

    sql = "explain analyze select * from person;";
    explain = new PostgresExplainAnalyzer(null, sql, 16);
    explain.checkContext();
    options = explain.getData();
    assertNotNull(options);
    assertEquals(1, options.size());
    assertEquals("verbose", options.get(0));

  }
}
