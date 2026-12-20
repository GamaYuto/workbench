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

import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.OracleDbTest;

import workbench.db.DbObject;
import workbench.db.WbConnection;

import workbench.sql.wbcommands.SourceTableArgument;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@OracleDbTest
public class OracleSourceTableArgumentTest
  extends WbTestCase
{

  public OracleSourceTableArgumentTest()
  {
    super("OracleSourceTableArgumentTest");
  }

  @BeforeAll
  public static void setUpClass()
    throws Exception
  {
    OracleTestUtil.initTestCase();
  }

  @AfterAll
  public static void tearDownClass()
    throws Exception
  {
    OracleTestUtil.cleanUpTestCase();
  }

  @Test
  public void testGetTables()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con, "Oracle not available");

    String script =
      """
      create table first_table (id integer);
      create table second_table (id integer);
      commit;
      """;

    TestUtil.executeScript(con, script);

    String schema = con.getCurrentSchema();
    String tableNames = null;
    String excludedNames = null;
    SourceTableArgument parser = new SourceTableArgument(tableNames, excludedNames, schema, con);
    List<DbObject> tables = parser.getObjects();
    assertEquals(2, tables.size());
    assertEquals(0, parser.getMissingTables().size());
  }

}
