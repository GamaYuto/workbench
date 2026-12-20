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
package workbench.dbms.postgres;


import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.PostgresDbTest;

import workbench.db.JdbcUtils;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@PostgresDbTest
public class PostgresRangeTypeReaderTest
  extends WbTestCase
{

  public PostgresRangeTypeReaderTest()
  {
    super("RangeTypeTest");
  }

  @AfterAll
  public static void tearDownClass()
    throws Exception
  {
    PostgresTestUtil.cleanUpTestCase();
  }

  @Test
  public void testRetrieveRangeTypes()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);
    if (!JdbcUtils.hasMinimumServerVersion(con, "9.2")) return;

    String sql =
      "create type timerange as range (subtype=time);\n" +
      "commit;";
    TestUtil.executeScript(con, sql);

    PostgresRangeTypeReader reader = new PostgresRangeTypeReader();
    List<PgRangeType> types = reader.getRangeTypes(con, null, null);
    assertEquals(1, types.size());
    PgRangeType type = types.get(0);
    assertEquals("timerange", type.getObjectName());
    CharSequence source = type.getSource(con);
    assertNotNull(source);
    String expected;
    if (JdbcUtils.hasMinimumServerVersion(con, "14"))
    {
      expected = "CREATE TYPE timerange AS RANGE\n(\n  SUBTYPE = time without time zone,\n  MULTIRANGE_TYPE_NAME = timemultirange\n);";
    }
    else
    {
      expected = "CREATE TYPE timerange AS RANGE\n(\n  SUBTYPE = time without time zone\n);";
    }
    assertEquals(expected, source.toString());
  }

}
