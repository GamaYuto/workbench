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

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.OracleDbTest;

import workbench.db.WbConnection;

import workbench.sql.DelimiterDefinition;
import workbench.sql.StatementRunnerResult;
import workbench.sql.wbcommands.WbSchemaReport;

import workbench.util.FileUtil;
import workbench.util.WbFile;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@OracleDbTest
public class WbSchemaReportOracleTest
  extends WbTestCase
{
  public WbSchemaReportOracleTest()
  {
    super("WbSchemaReportOracleTest");
  }

  @BeforeAll
  public static void setUpClass()
    throws Exception
  {
    OracleTestUtil.initTestCase();
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con);

    TestUtil.executeScript(con,
      "CREATE SEQUENCE seq_one;"  +
      "create table foo (id integer);\n" +
      "create table bar (id integer not null primary key);\n " +
      "create view v_foo as select * from foo;"
      );

    TestUtil.executeScript(con,
      "CREATE OR REPLACE PROCEDURE some_proc \n" +
      "IS \n" +
      "BEGIN \n" +
      " null; \n" +
      "END some_proc; \n" +
      "/\n", DelimiterDefinition.DEFAULT_ORA_DELIMITER);

    TestUtil.executeScript(con,
      "CREATE OR REPLACE PROCEDURE proc_two \n" +
      "IS \n" +
      "BEGIN \n" +
      " null; \n" +
      "END proc_two; \n" +
      "/\n", DelimiterDefinition.DEFAULT_ORA_DELIMITER);

  }

  @AfterAll
  public static void tearDownClass()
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

    WbSchemaReport reporter = new WbSchemaReport();
    reporter.setConnection(con);

    TestUtil util = getTestUtil();
    WbFile output = util.getFile("ora_rep.xml");
    String sql = "WbSchemaReport -tables=* -types=table,sequence -file='" + output.getFullPath() + "'";
    StatementRunnerResult result = reporter.execute(sql);
    assertTrue(output.exists());

    String xml = FileUtil.readFile(output, "UTF-8");

    String count = TestUtil.getXPathValue(xml, "count(/schema-report/table-def)");
    assertEquals("2", count);

    count = TestUtil.getXPathValue(xml, "count(/schema-report/sequence-def)");
    assertEquals("1", count);

    assertTrue(output.delete());

    sql = "WbSchemaReport -types=table,view -file='" + output.getFullPath() + "'";
    result = reporter.execute(sql);
    assertTrue(output.exists());

    xml = FileUtil.readFile(output, "UTF-8");

    count = TestUtil.getXPathValue(xml, "count(/schema-report/table-def)");
    assertEquals( "2", count);

    count = TestUtil.getXPathValue(xml, "count(/schema-report/sequence-def)");
    assertEquals("0", count);

    count = TestUtil.getXPathValue(xml, "count(/schema-report/view-def)");
    assertEquals("1", count);

    sql = "WbSchemaReport -includeSequences=true -includeViews=true -file='" + output.getFullPath() + "'";
    result = reporter.execute(sql);
    assertTrue(output.exists());

    xml = FileUtil.readFile(output, "UTF-8");

    count = TestUtil.getXPathValue(xml, "count(/schema-report/table-def)");
    assertEquals("2", count);

    count = TestUtil.getXPathValue(xml, "count(/schema-report/sequence-def)");
    assertEquals("1", count);

    count = TestUtil.getXPathValue(xml, "count(/schema-report/view-def)");
    assertEquals("1", count);
    assertTrue(output.delete());

    sql = "WbSchemaReport -types=table,view,sequence -tables=s* -file='" + output.getFullPath() + "'";
    result = reporter.execute(sql);
    assertTrue(output.exists());

    xml = FileUtil.readFile(output, "UTF-8");

    count = TestUtil.getXPathValue(xml, "count(/schema-report/table-def)");
    assertEquals("0", count);
    count = TestUtil.getXPathValue(xml, "count(/schema-report/sequence-def)");
    assertEquals("1", count);
    assertTrue(output.delete());

    sql = "WbSchemaReport -objectTypeNames=procedure:s* -file='" + output.getFullPath() + "'";
    result = reporter.execute(sql);
    assertTrue(output.exists());

    xml = FileUtil.readFile(output, "UTF-8");
    count = TestUtil.getXPathValue(xml, "count(/schema-report/proc-def)");
    assertEquals("1", count);
    String name = TestUtil.getXPathValue(xml, "/schema-report/proc-def/proc-name");
    assertEquals("SOME_PROC", name);

  }

}
