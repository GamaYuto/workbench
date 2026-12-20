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

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.resource.ResourceMgr;

import workbench.sql.StatementRunner;
import workbench.sql.StatementRunnerResult;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class WbFeedbackTest
  extends WbTestCase
{

  public WbFeedbackTest()
  {
    super("WbFeedbackTest");
  }

  @Test
  public void testEcho()
    throws Exception
  {
    TestUtil util = new TestUtil("testEchoExec");
    util.prepareEnvironment();
    StatementRunner runner = new StatementRunner();
    WbFeedback echo = new WbFeedback("ECHO");
    runner.addCommand(echo);
    String sql = "--this is a test\n\techo\t    off";
    StatementRunnerResult result = runner.runStatement(sql);
    assertTrue(result.isSuccess());
    assertFalse(runner.getVerboseLogging());

    sql = "--this is a test\n\techo\t    on";
    result = runner.runStatement(sql);
    assertTrue(result.isSuccess());
    assertTrue(runner.getVerboseLogging());

    sql = "--this is a test\n\techo\t    bla";
    result = runner.runStatement(sql);
    assertFalse(result.isSuccess());

    sql = "--this is a test\n\techo";
    result = runner.runStatement(sql);
    String msg = result.getMessages().toString().trim();
    String expected = ResourceMgr.getString("MsgFeedbackEnabled");
    assertEquals(expected, msg);
    assertTrue(result.isSuccess());
  }

}
