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
import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.Map;

import workbench.TestUtil;
import workbench.WbTestCase;

import workbench.db.ConnectionMgr;

import workbench.storage.PkMapping;

import workbench.sql.SqlCommand;
import workbench.sql.StatementRunner;
import workbench.sql.StatementRunnerResult;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class WbLoadPkMappingTest
  extends WbTestCase
{

  public WbLoadPkMappingTest()
  {
    super("WbLoadPkMappingTest");
  }

  @AfterAll
  public static void tearDown()
  {
    PkMapping.getInstance().clear();
  }

  @Test
  public void testExecute()
    throws Exception
  {
    TestUtil util = getTestUtil();
    StatementRunner runner;

    try
    {
      util.prepareEnvironment();
      runner = util.createConnectedStatementRunner();

      File f = new File(util.getBaseDir(), "pkmapping.def");
      PrintWriter w = new PrintWriter(new FileWriter(f));
      w.println("junitpk=id,name");
      w.close();

      String sql = "-- load mapping from a file \n     " + WbLoadPkMapping.VERB + "\n -file='" + f.getAbsolutePath() + "'";
      SqlCommand command = runner.getCommandToUse(sql);
      assertTrue(command instanceof WbLoadPkMapping);
      StatementRunnerResult result = runner.runStatement(sql);
      assertTrue(result.isSuccess());

      Map mapping = PkMapping.getInstance().getMapping();
      String cols = (String)mapping.get("junitpk");
      assertEquals("id,name", cols);
    }
    finally
    {
      ConnectionMgr.getInstance().disconnectAll();
    }
  }

}
