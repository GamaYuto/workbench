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
package workbench.dbms.mysql;

import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.MySQLTest;
import workbench.resource.Settings;

import workbench.db.ProcedureDefinition;
import workbench.db.WbConnection;

import workbench.sql.DelimiterDefinition;
import workbench.sql.parser.ParserType;
import workbench.sql.parser.ScriptParser;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@MySQLTest
public class MySqlProcedureReaderTest
  extends WbTestCase
{

  public MySqlProcedureReaderTest()
  {
    super("MySqlProcedureReaderTest");
  }

  @BeforeAll
  public static void setUpClass()
    throws Exception
  {
    MySQLTestUtil.initTestcase("MySqlProcedureReaderTest");
    WbConnection con = MySQLTestUtil.getMySQLConnection();
    if (con == null) return;
    String sql =
      "CREATE PROCEDURE simpleproc (OUT param1 INT) \n"+
      "BEGIN \n" +
      "   SELECT COUNT(*) INTO param1 FROM t;\n" +
      "END\n" +
      "/";
    TestUtil.executeScript(con, sql, DelimiterDefinition.DEFAULT_ORA_DELIMITER);
  }

  @AfterAll
  public static void tearDownClass()
    throws Exception
  {
    WbConnection con = MySQLTestUtil.getMySQLConnection();
    if (con == null) return;
    String sql =
      "DROP PROCEDURE simpleproc;";
    TestUtil.executeScript(con, sql);
    MySQLTestUtil.cleanUpTestCase();
  }

  @Test
  public void testGetProcedureHeader()
    throws Exception
  {
    WbConnection con = MySQLTestUtil.getMySQLConnection();
    assertNotNull(con);

    List<ProcedureDefinition> procs = con.getMetadata().getProcedureReader().getProcedureList(MySQLTestUtil.DB_NAME, null, null);
    assertNotNull(procs);
    assertEquals(1, procs.size());
    ProcedureDefinition proc = procs.get(0);
    assertEquals("simpleproc", proc.getProcedureName());
    con.getProfile().setAlternateDelimiter(DelimiterDefinition.DEFAULT_ORA_DELIMITER);
    String source = proc.getSource(con).toString();
//    System.out.println(source);
    ScriptParser p = new ScriptParser(source, ParserType.MySQL);
    p.setAlternateDelimiter(Settings.getInstance().getAlternateDelimiter(con, DelimiterDefinition.DEFAULT_ORA_DELIMITER));
    assertEquals(1, p.getSize());
    String create = p.getCommand(0);
    String expected =
      "CREATE PROCEDURE simpleproc (OUT param1 INT)\n"+
      "BEGIN \n" +
      "   SELECT COUNT(*) INTO param1 FROM t;\n" +
      "END";
    assertEquals(expected, create.trim());
  }
}
