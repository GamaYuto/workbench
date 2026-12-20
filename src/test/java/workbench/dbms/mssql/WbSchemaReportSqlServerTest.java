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

import workbench.sql.StatementRunnerResult;
import workbench.sql.wbcommands.WbSchemaReport;

import workbench.util.FileUtil;
import workbench.util.WbFile;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@MsSQLTest
public class WbSchemaReportSqlServerTest
  extends WbTestCase
{
  public WbSchemaReportSqlServerTest()
  {
    super("WbSchemaReportSqlServerTest");
  }

  @BeforeAll
  public static void setUpClass()
    throws Exception
  {
    SQLServerTestUtil.initTestcase("report_test");
    WbConnection con = SQLServerTestUtil.getSQLServerConnection();

    TestUtil.executeScript(con,
      "create table foo (id integer);\n" +
      "create table bar (id integer not null primary key);\n " +
      "create view v_foo as select * from foo; \n" +
      "create view foo_view as select * from foo; \n" +
      "create schema s2; \n" +
      "create table s2.fx (id integer); \n" +
      "commit;"
      );
  }

  @AfterAll
  public static void tearDownClass()
    throws Exception
  {
    WbConnection con = SQLServerTestUtil.getSQLServerConnection();
    SQLServerTestUtil.dropAllObjects(con);
    TestUtil.executeScript(con,
      "drop table s2.fx;\n" +
      "drop schema s2;\n" +
      "commit;");
  }

  @Test
  public void testExecute()
    throws Exception
  {
    WbConnection con = SQLServerTestUtil.getSQLServerConnection();
    assertNotNull(con);

    WbSchemaReport reporter = new WbSchemaReport();
    reporter.setConnection(con);

    TestUtil util = getTestUtil();
    WbFile output = util.getFile("ms_diff.xml");
    String sql = "WbSchemaReport -schemas=dbo -types=table -file='" + output.getFullPath() + "'";
    StatementRunnerResult result = reporter.execute(sql);
    assertTrue(output.exists(), result.getMessages().toString());

    String xml = FileUtil.readFile(output, "UTF-8");

    String count = TestUtil.getXPathValue(xml, "count(/schema-report/table-def)");
    assertEquals("2", count);

    assertTrue(output.delete());

    sql = "WbSchemaReport -types=table,view -file='" + output.getFullPath() + "'";
    result = reporter.execute(sql);
    assertTrue(output.exists(), result.getMessages().toString());

    xml = FileUtil.readFile(output, "UTF-8");

    count = TestUtil.getXPathValue(xml, "count(/schema-report/table-def)");
    assertEquals("2", count);

    count = TestUtil.getXPathValue(xml, "count(/schema-report/view-def)");
    assertEquals("2", count);

    assertTrue(output.delete());

    sql = "WbSchemaReport -includeViews=true -file='" + output.getFullPath() + "'";
    result = reporter.execute(sql);
    assertTrue(output.exists(), result.getMessages().toString());

    xml = FileUtil.readFile(output, "UTF-8");

    count = TestUtil.getXPathValue(xml, "count(/schema-report/table-def)");
    assertEquals("2", count);

    count = TestUtil.getXPathValue(xml, "count(/schema-report/view-def)");
    assertEquals("2", count);
    assertTrue(output.delete());

    sql = "WbSchemaReport -objectTypeNames=table:f* -objectTypeNames=view:v* -file='" + output.getFullPath() + "'";
    result = reporter.execute(sql);
    assertTrue(output.exists(), result.getMessages().toString());

    xml = FileUtil.readFile(output, "UTF-8");

    count = TestUtil.getXPathValue(xml, "count(/schema-report/table-def)");
    assertEquals("1", count);

    count = TestUtil.getXPathValue(xml, "count(/schema-report/table-def[@name='foo'])");
    assertEquals("1", count);

    count = TestUtil.getXPathValue(xml, "count(/schema-report/view-def)");
    assertEquals("1", count);
    count = TestUtil.getXPathValue(xml, "count(/schema-report/view-def[@name='v_foo'])");
    assertEquals("1", count);

    assertTrue(output.delete());

    sql = "WbSchemaReport -objectTypeNames=table:dbo.f* -objectTypeNames=table:s2.f* -file='" + output.getFullPath() + "'";
    result = reporter.execute(sql);
    assertTrue(output.exists(), result.getMessages().toString());
    xml = FileUtil.readFile(output, "UTF-8");

    count = TestUtil.getXPathValue(xml, "/schema-report/table-def[@name='fx']/table-schema/text()");
    assertEquals("s2", count);

    count = TestUtil.getXPathValue(xml, "/schema-report/table-def[@name='foo']/table-schema/text()");
    assertEquals("dbo", count);

  }

}
