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
package workbench.dbms.ibm;

import java.sql.SQLException;
import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.IbmDb2Test;

import workbench.db.ProcedureDefinition;
import workbench.db.ProcedureReader;
import workbench.db.WbConnection;

import workbench.sql.DelimiterDefinition;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@IbmDb2Test
public class Db2ProcedureReaderTest
  extends WbTestCase
{
  public Db2ProcedureReaderTest()
  {
    super("Db2ProcedureReaderTest");
  }

  @BeforeAll
  public static void setUpClass()
    throws Exception
  {
    Db2TestUtil.initTestCase();
    WbConnection con = Db2TestUtil.getDb2Connection();
    if (con == null) return;

    String sql = "create or replace procedure " + Db2TestUtil.getSchemaName() + ".wb_test () \n" +
             "language SQL \n" +
             "begin \n" +
             "end \n" +
             "/\n" +
             "commit\n" +
             "/\n";
    TestUtil.executeScript(con, sql, DelimiterDefinition.DEFAULT_ORA_DELIMITER);
  }

  @AfterAll
  public static void tearDownClass()
    throws Exception
  {
    WbConnection con = Db2TestUtil.getDb2Connection();
    if (con == null) return;

    String sql =
      "drop procedure " + Db2TestUtil.getSchemaName() + ".wb_test; \n" +
      "commit;\n";
    TestUtil.executeScript(con, sql);
    Db2TestUtil.cleanUpTestCase();
  }

  @Test
  public void testGetProcedures()
    throws SQLException
  {
    WbConnection con = Db2TestUtil.getDb2Connection();
    if (con == null) fail("No connection available");

    ProcedureReader reader = con.getMetadata().getProcedureReader();
    assertTrue(reader instanceof Db2ProcedureReader);

    List<ProcedureDefinition> procs = reader.getProcedureList(null, Db2TestUtil.getSchemaName(), null);

    con.getProfile().setAlternateDelimiter(DelimiterDefinition.DEFAULT_ORA_DELIMITER);
    assertNotNull(procs);
    assertEquals(1, procs.size());
    CharSequence source = procs.get(0).getSource(con);
    String expected =
      "create or replace procedure " + Db2TestUtil.getSchemaName() + ".wb_test () \n" +
      "language SQL \n" +
      "begin \n" +
      "end\n" +
      "/";
    assertEquals(expected, source.toString().trim());
  }
}
