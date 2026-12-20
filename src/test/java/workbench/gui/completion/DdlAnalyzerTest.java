/*
 * This file is part of SQL Workbench/J, https://www.sql-workbench.eu
 *
 * Copyright 2002-2026 Thomas Kellerer.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * You may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */
package workbench.gui.completion;

import workbench.WbTestCase;

import workbench.db.ConnectionMgr;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class DdlAnalyzerTest
  extends WbTestCase
{

  public DdlAnalyzerTest()
  {
    super("DdlAnalyzerTest");
  }

  @AfterEach
  public void tearDown()
    throws Exception
  {
    ConnectionMgr.getInstance().disconnectAll();
  }

  @Test
  public void testTruncate()
    throws Exception
  {
    WbConnection con = getTestUtil().getConnection("ddl_analyzer_test");
    DdlAnalyzer ddl = new DdlAnalyzer(con, "truncate table some_schema. ", 26);
    ddl.checkContext();
    assertEquals(BaseAnalyzer.CONTEXT_TABLE_LIST, ddl.getContext());
    assertNotNull(ddl.getNamespaceForTableList());
    assertEquals("some_schema", ddl.getNamespaceForTableList().getSchema());
  }

}
