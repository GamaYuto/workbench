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

import java.sql.ResultSet;
import java.sql.Statement;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.OracleDbTest;

import workbench.db.WbConnection;
import workbench.db.exporter.RowDataConverter;
import workbench.db.exporter.TextRowDataConverter;

import workbench.storage.ResultInfo;
import workbench.storage.RowData;
import workbench.storage.reader.OracleRowDataReader;
import workbench.storage.reader.RowDataReader;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@OracleDbTest
public class OracleRowDataConverterTest
  extends WbTestCase
{
  public OracleRowDataConverterTest()
  {
    super("OracleCompletionTest");
  }

  @BeforeAll
  public static void setUpClass()
    throws Exception
  {
    OracleTestUtil.initTestCase();

    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con);

    String sql =
      """
      CREATE TABLE ts_test (ts_value timestamp(6));
      insert into ts_test (ts_value) values (timestamp '0001-01-01 00:00:00');
      commit;
      """;
    TestUtil.executeScript(con, sql, true);
  }

  @AfterAll
  public static void tearDownClass()
    throws Exception
  {
    OracleTestUtil.cleanUpTestCase();
  }

  @Test
  public void testTimestampFormatter()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con);

    RowDataConverter converter = new TextRowDataConverter();
    converter.setDefaultTimestampFormat("yyyy-MM-dd HH:mm:ss");

    try (Statement stmt = con.createStatement();
      ResultSet rs = stmt.executeQuery("select * from ts_test");)
    {
      ResultInfo info = new ResultInfo(rs.getMetaData(), con);
      RowDataReader reader = new OracleRowDataReader(info, con);
      converter.setResultInfo(info);
      rs.next();
      RowData row = reader.read(rs, true);
      StringBuilder text = converter.convertRowData(row, 0);
      assertNotNull(text);
      assertEquals("0001-01-01 00:00:00", text.toString().trim());
    }
  }
}
