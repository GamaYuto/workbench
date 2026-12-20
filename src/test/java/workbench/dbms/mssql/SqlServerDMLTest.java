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

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.MsSQLTest;

import workbench.db.JdbcUtils;
import workbench.db.WbConnection;

import workbench.storage.DataStore;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@MsSQLTest
public class SqlServerDMLTest
  extends WbTestCase
{

  public SqlServerDMLTest()
  {
    super("SqlServerDMLTest");
  }

  @BeforeAll
  public static void setUpClass()
    throws Exception
  {
    SQLServerTestUtil.initTestcase("SqlServerDropTest");
    WbConnection conn = SQLServerTestUtil.getSQLServerConnection();
    SQLServerTestUtil.dropAllObjects(conn);
  }

  @AfterAll
  public static void tearDownClass()
    throws Exception
  {
    WbConnection conn = SQLServerTestUtil.getSQLServerConnection();
    SQLServerTestUtil.dropAllObjects(conn);
  }

  @Test
  public void testUpdateDatastore()
    throws SQLException
  {
    WbConnection con = SQLServerTestUtil.getSQLServerConnection();
    assertNotNull(con);

    TestUtil.executeScript(con,
      "create table gen_test(pk_col integer not null primary key identity, some_data varchar(100)); \n" +
      "insert into gen_test (some_data) values ('foobar'); \n" +
      "commit;");

    String sql = "select pk_col, some_data from gen_test";

    Statement stmt = con.createStatement();
    ResultSet rs = stmt.executeQuery(sql);
    DataStore ds = new DataStore(rs, con);

    JdbcUtils.closeAll(rs, stmt);

    ds.setGeneratingSql(sql);
    ds.checkUpdateTable(con);

    // change the existing row
    ds.setValue(0, 1, "bar");

    // add a new row to retrieve the identity value
    int row = ds.addRow();
    ds.setValue(row, 1, "foo");
    ds.updateDb(con, null);
    int id = ds.getValueAsInt(row, 0, Integer.MIN_VALUE);
    assertEquals(2, id);

    // make sure the modified row was not changed
    id = ds.getValueAsInt(0, 0, Integer.MIN_VALUE);
    assertEquals(1, id);

    // make sure no existing row is changed when deleting something
    ds.deleteRow(0);
    ds.updateDb(con, null);
    id = ds.getValueAsInt(0, 0, Integer.MIN_VALUE);
    assertEquals(2, id);
  }

}
