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

import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.MsSQLTest;

import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@MsSQLTest
public class SqlServerTypeReaderTest
  extends WbTestCase
{

  public SqlServerTypeReaderTest()
  {
    super("SqlServerSynonymReaderTest");
  }

  @BeforeAll
  public static void setUpClass()
    throws Exception
  {
    SQLServerTestUtil.initTestcase("SqlServerTypeReaderTest");
    WbConnection conn = SQLServerTestUtil.getSQLServerConnection();
    SQLServerTestUtil.dropAllObjects(conn);

    String sql =
      "CREATE TYPE address_type \n" +
      "AS \n" +
      "TABLE \n" +
      "( \n" +
      "   streetname  varchar(50), \n" +
      "   city        varchar(50)     DEFAULT ('Munich'), \n" +
      "   some_value  numeric(12,4) \n" +
      ");\n" +
      "CREATE TYPE code_type \n" +
      "AS \n" +
      "TABLE \n" +
      "( \n" +
      "   code   integer, \n" +
      "   value  varchar(50) \n" +
      ");\n" +
      "create type int_alias from integer not null\n" +
      "commit;";
    TestUtil.executeScript(conn, sql);
  }

  @AfterAll
  public static void tearDownClass()
    throws Exception
  {
    WbConnection conn = SQLServerTestUtil.getSQLServerConnection();
    SQLServerTestUtil.dropAllObjects(conn);
  }


  @Test
  public void testReader()
    throws Exception
  {
    WbConnection conn = SQLServerTestUtil.getSQLServerConnection();
    assertNotNull(conn);
    List<TableIdentifier> types = conn.getMetadata().getObjectList(null, new String[] { "TYPE" });
    assertNotNull(types);
    assertEquals(3, types.size());
    assertEquals("address_type", types.get(0).getObjectName());
    assertEquals("code_type", types.get(1).getObjectName());
    assertEquals("int_alias", types.get(2).getObjectName());

    String source = types.get(0).getSource(conn).toString().trim();
    String expected =
      "CREATE TYPE dbo.address_type\n" +
      "AS\n" +
      "TABLE\n" +
      "(\n" +
      "   streetname  varchar(50),\n" +
      "   city        varchar(50)     DEFAULT ('Munich'),\n" +
      "   some_value  numeric(12,4)\n" +
      ");";
//    System.out.println("----------------\n" + source + "\n++++++++++++\n" + expected);
    assertEquals(expected, source);

    source = types.get(1).getSource(conn).toString().trim();
    expected =
      "CREATE TYPE dbo.code_type\n" +
      "AS\n" +
      "TABLE\n" +
      "(\n" +
      "   code   int,\n" +
      "   value  varchar(50)\n" +
      ");";
//    System.out.println("----------------\n" + source + "\n++++++++++++\n" + expected);
    assertEquals(expected, source);

    source = types.get(2).getSource(conn).toString().trim();
    expected =
      "CREATE TYPE dbo.int_alias\n" +
      "  FROM int NOT NULL;";

//    System.out.println("----------------\n" + source + "\n++++++++++++\n" + expected);
    assertEquals(expected, source);
  }
}
