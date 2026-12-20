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

import java.sql.SQLException;
import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.MsSQLTest;

import workbench.db.ConnectionMgr;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@MsSQLTest
public class SqlServerRuleReaderTest
  extends WbTestCase
{
  public SqlServerRuleReaderTest()
  {
    super("SqlServerRuleReaderTest");
  }

  @BeforeAll
  public static void setUp()
    throws Exception
  {
    SQLServerTestUtil.initTestcase("SqlServerRuleReaderTest");
    WbConnection conn = SQLServerTestUtil.getSQLServerConnection();

    SQLServerTestUtil.dropAllObjects(conn);

    TestUtil.executeScript(conn,
      "CREATE rule positive_value as @value > 0;\n" +
      "COMMIT;\n"
    );
  }

  @AfterAll
  public static void tearDown()
    throws Exception
  {
    WbConnection con = SQLServerTestUtil.getSQLServerConnection();

    SQLServerTestUtil.dropAllObjects(con);
    ConnectionMgr.getInstance().disconnect(con);
  }

  @Test
  public void testGetRuleList()
    throws SQLException
  {
    WbConnection con = SQLServerTestUtil.getSQLServerConnection();
    assertNotNull(con);
    try
    {
      List<TableIdentifier> objects = con.getMetadata().getObjectList(null, new String[] { "RULE" } );
      assertEquals(1, objects.size());
      TableIdentifier tbl = objects.get(0);
      assertEquals("RULE", tbl.getType());
      CharSequence source = tbl.getSource(con);
      assertNotNull(source);
      assertEquals("CREATE rule positive_value as @value > 0;", source.toString().trim());
    }
    finally
    {
      ConnectionMgr.getInstance().disconnect(con);
    }
  }

  @Test
  public void testHandlesType()
  {
    SqlServerRuleReader reader = new SqlServerRuleReader();
    assertTrue(reader.handlesType("RULE"));
    assertTrue(reader.handlesType(new String[] {"TABLE", "RULE"}));
  }

  @Test
  public void testSupportedTypes()
  {
    SqlServerRuleReader reader = new SqlServerRuleReader();
    List<String> types = reader.supportedTypes();
    assertTrue(types.contains("RULE"));
  }

}
