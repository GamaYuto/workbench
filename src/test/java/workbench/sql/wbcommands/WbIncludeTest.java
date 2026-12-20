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
package workbench.sql.wbcommands;

import java.io.File;

import workbench.TestUtil;
import workbench.WbTestCase;

import workbench.db.ConnectionMgr;
import workbench.db.WbConnection;

import workbench.storage.DataStore;

import workbench.sql.StatementRunner;
import workbench.sql.StatementRunnerResult;
import workbench.sql.VariablePool;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class WbIncludeTest
  extends WbTestCase
{
  private final TestUtil util;
  private StatementRunner runner;

  public WbIncludeTest()
  {
    super("WbIncludeTest");
    util = getTestUtil();
  }

  @BeforeEach
  public void setUp()
    throws Exception
  {
    util.emptyBaseDirectory();
    runner = util.createConnectedStatementRunner();
  }

  @Test
  public void testConditionalInclude()
    throws Exception
  {
    try
    {
      WbConnection con = runner.getConnection();

      TestUtil.executeScript(con,
        "create table include_test (some_name varchar(100));\n" +
        "commit;");

      String encoding = "ISO-8859-1";
      File scriptFile = new File(util.getBaseDir(), "test_1.sql");

      TestUtil.writeFile(scriptFile, "insert into include_test (some_name) values ('one');", encoding);

      String sql = "WbInclude -ifDefined=foobar -file='" + scriptFile.getAbsolutePath() + "'";

      StatementRunnerResult result = runner.runStatement(sql);
      assertTrue(result.isSuccess(), result.getMessages().toString());

      Number cnt = (Number)TestUtil.getSingleQueryValue(con, "select count(*) from include_test");
      int count = cnt.intValue();
      assertEquals(0, count);

      VariablePool.getInstance().setParameterValue("foobar", "test");
      result = runner.runStatement(sql);
      assertTrue(result.isSuccess(), result.getMessages().toString());

      cnt = (Number)TestUtil.getSingleQueryValue(con, "select count(*) from include_test");
      count = cnt.intValue();
      assertEquals(1, count);

      TestUtil.executeScript(con,
        "delete from include_test;" +
        "commit;");

      VariablePool.getInstance().setParameterValue("debug", "false");
      sql = "WbInclude -ifEquals='debug=true' -file='" + scriptFile.getAbsolutePath() + "'";
      result = runner.runStatement(sql);
      assertTrue(result.isSuccess(), result.getMessages().toString());

      cnt = (Number)TestUtil.getSingleQueryValue(con, "select count(*) from include_test");
      count = cnt.intValue();
      assertEquals(0, count);

      VariablePool.getInstance().setParameterValue("debug", "foobar");
      sql = "WbInclude -ifEquals='debug=foobar' -file='" + scriptFile.getAbsolutePath() + "'";
      result = runner.runStatement(sql);
      assertTrue(result.isSuccess(), result.getMessages().toString());

      cnt = (Number)TestUtil.getSingleQueryValue(con, "select count(*) from include_test");
      count = cnt.intValue();
      assertEquals(1, count);
    }
    finally
    {
      ConnectionMgr.getInstance().disconnectAll();
    }
  }

  @Test
  public void testMultipleFiles()
    throws Exception
  {
    try
    {
      WbConnection con = runner.getConnection();

      TestUtil.executeScript(con,
        "create table include_test (some_name varchar(100));\n" +
        "commit;");

      String encoding = "ISO-8859-1";
      File scriptFile = new File(util.getBaseDir(), "test_1.sql");

      TestUtil.writeFile(scriptFile, "insert into include_test (some_name) values ('one');", encoding);

      scriptFile = new File(util.getBaseDir(), "test_2.sql");

      TestUtil.writeFile(scriptFile,
        "insert into include_test (some_name) values ('two');\n"+
        "commit;\n", encoding);

      String sql = "WbInclude -file='" + util.getBaseDir() + "/test*.sql'";

      StatementRunnerResult result = runner.runStatement(sql);
      assertTrue(result.isSuccess(), result.getMessages().toString());

      int count = TestUtil.getNumberValue(con, "select count(*) from include_test");
      assertEquals(2, count);
    }
    finally
    {
      ConnectionMgr.getInstance().disconnectAll();
    }
  }

  @Test
  public void testAlternateInclude()
    throws Exception
  {
    try
    {
      WbConnection con = runner.getConnection();

      TestUtil.executeScript(con,
        "create table include_test (file_name varchar(100));\n" +
        "commit;");

      String encoding = "ISO-8859-1";
      File scriptFile = new File(util.getBaseDir(), "test.sql");

      TestUtil.writeFile(scriptFile,
        "insert into include_test (file_name) values ('" + scriptFile.getAbsolutePath() + "');\n"+
        "commit;\n", encoding);

      String sql = "-- comment\n\n@test.sql\n";
      StatementRunnerResult result = runner.runStatement(sql);
      assertTrue(result.isSuccess());

      int count = TestUtil.getNumberValue(con, "select count(*) from include_test");
      assertEquals(1, count);
    }
    finally
    {
      ConnectionMgr.getInstance().disconnectAll();
    }
  }

  @Test
  public void testFileNotFound()
    throws Exception
  {
    try
    {
      StatementRunnerResult result = runner.runStatement("WbInclude -file=/this/will/not/be/there/i_hope.sql");
      assertFalse(result.isSuccess());
      String msg = result.getMessages().toString();
      assertTrue(msg.contains("not found"));
    }
    finally
    {
      ConnectionMgr.getInstance().disconnectAll();
    }
  }

  @Test
  public void testNestedInclude()
    throws Exception
  {
    try
    {
      WbConnection con = runner.getConnection();

      File subdir1 = new File(util.getBaseDir(), "subdir1");
      subdir1.mkdir();

      File include1 = new File(subdir1, "include1.sql");

      TestUtil.executeScript(con,
        "create table include_test (id integer, file_name varchar(100));\n" +
        "commit;\n");

      String encoding = "ISO-8859-1";

      TestUtil.writeFile(include1,
        "insert into include_test (id, file_name) values (1, '" + include1.getAbsolutePath() + "');\n" +
        "commit;\n", encoding);

      File main = new File(util.getBaseDir(), "main.sql");

      TestUtil.writeFile(main,
        "insert into include_test (id, file_name) values (2, '" + main.getAbsolutePath() + "');\n" +
        "commit;\n" +
        "@./" + subdir1.getName() + "/" + include1.getName() + "\n", encoding);

      StatementRunnerResult result = runner.runStatement("wbinclude -file='" + main.getAbsolutePath() + "';\n");
      assertTrue(result.isSuccess());

      DataStore ds = TestUtil.getQueryResult(con, "select file_name from include_test order by id");
      assertEquals(2, ds.getRowCount());
      assertEquals(main.getAbsolutePath(), ds.getValueAsString(1, 0));
      assertEquals(include1.getAbsolutePath(), ds.getValueAsString(0, 0));
    }
    finally
    {
      ConnectionMgr.getInstance().disconnectAll();
    }
  }

}
