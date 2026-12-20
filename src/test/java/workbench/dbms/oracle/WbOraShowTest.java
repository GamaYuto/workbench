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

import workbench.WbTestCase;
import workbench.dbms.OracleDbTest;

import workbench.db.WbConnection;

import workbench.sql.StatementRunner;
import workbench.sql.StatementRunnerResult;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@OracleDbTest
public class WbOraShowTest
  extends WbTestCase
{
  public WbOraShowTest()
  {
    super("WbOraShowTest");
  }

  @BeforeAll
  public static void setUpClass()
    throws Exception
  {
    OracleTestUtil.initTestCase();
  }

  @AfterAll
  public static void tearDown()
    throws Exception
  {
    OracleTestUtil.cleanUpTestCase();
  }


  @Test
  public void testExecute()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con);

    StatementRunner runner = getTestUtil().createConnectedStatementRunner(con);

    StatementRunnerResult result = runner.runStatement("create procedure nocando as begin null end;");

    assertFalse(result.isSuccess());
    result = runner.runStatement("show errors nocando");
    assertTrue(result.isSuccess());
    String msg = result.getMessages().toString();
//    System.out.println(msg);
    assertTrue(msg.startsWith("Errors for PROCEDURE NOCANDO"));
    assertTrue(msg.contains("PLS-00103"));
  }

}
