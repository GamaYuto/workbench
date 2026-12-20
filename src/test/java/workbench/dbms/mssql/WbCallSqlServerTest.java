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
package workbench.dbms.mssql;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.MsSQLTest;

import workbench.db.WbConnection;

import workbench.sql.DelimiterDefinition;
import workbench.sql.StatementRunner;
import workbench.sql.StatementRunnerResult;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@MsSQLTest
public class WbCallSqlServerTest
  extends WbTestCase
{
  public WbCallSqlServerTest()
  {
    super("WbCallSqlServerTest");
  }

  @AfterAll
  public static void tearDownClass()
    throws Exception
  {
    WbConnection con = SQLServerTestUtil.getSQLServerConnection();
    SQLServerTestUtil.dropAllObjects(con);
  }

  @Test
  public void testMultipleResults()
    throws Exception
  {
    WbConnection con = SQLServerTestUtil.getSQLServerConnection();
    assertNotNull(con);

    String sql =
      "create table person (id integer, firstname varchar(100), lastname varchar(100));\n" +
      "insert into person values (1, 'Arthur', 'Dent'), (2, 'Zaphod', 'Beeblebrox');\n" +
      "commit;";

    TestUtil.executeScript(con, sql);

    String proc =
      "create procedure multi_result\n" +
      "as\n" +
      "  select * from person where id = 1;\n" +
      "  select * from person where id = 2;\n" +
      "GO\n";
    TestUtil.executeScript(con, proc, DelimiterDefinition.DEFAULT_MS_DELIMITER);


    StatementRunner runner = new StatementRunner();
    runner.setConnection(con);
    StatementRunnerResult result = runner.runStatement("exec multi_result");
    assertNotNull(result);
    assertTrue(result.isSuccess());
    assertEquals(2, result.getDataStores().size());
    assertEquals(1, result.getDataStores().get(0).getValueAsInt(0, 0, -1));
    assertEquals(2, result.getDataStores().get(1).getValueAsInt(0, 0, -1));
  }
}
