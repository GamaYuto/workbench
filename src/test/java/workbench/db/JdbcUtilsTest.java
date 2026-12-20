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
package workbench.db;

import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class JdbcUtilsTest
{

  @Test
  public void testGetUrlParameters()
  {
    assertEquals(0, JdbcUtils.getUrlParameters("jdbc:postgresql://localhost/postgres").size());
    Map<String, String> params1 = JdbcUtils.getUrlParameters("jdbc:postgresql://localhost/postgres?ssl=true&readOnlyMode=always");
    assertEquals(2, params1.size());
    assertEquals("true", params1.get("ssl"));
    assertEquals("always", params1.get("readOnlyMode"));

    Map<String, String> params2 = JdbcUtils.getUrlParameters("jdbc:postgresql://localhost/postgres?ssl=true");
    assertEquals(1, params2.size());
    assertEquals("true", params2.get("ssl"));
  }


  @Test
  public void testExtractPrefix()
  {
    assertEquals("jdbc:postgresql:", JdbcUtils.extractPrefix("jdbc:postgresql://localhost/postgres"));
    assertEquals("jdbc:jtds:", JdbcUtils.extractPrefix("jdbc:jtds:sqlserver://localhost/foobar"));
    assertEquals("jdbc:oracle:", JdbcUtils.extractPrefix("jdbc:oracle:thin:@//localhost:1521/oradb"));
  }

  @Test
  public void testExtractDBMSName()
  {
    assertEquals("postgresql", JdbcUtils.getDBMSName("jdbc:postgresql://localhost/postgres"));
    assertEquals("jtds", JdbcUtils.getDBMSName("jdbc:jtds:sqlserver://localhost/foobar"));
    assertEquals("oracle", JdbcUtils.getDBMSName("jdbc:oracle:thin:@//localhost:1521/oradb"));
  }

  @Test
  public void testExtractDBID()
  {
    assertEquals(DBID.Postgres.getId(), JdbcUtils.getDbIdFromUrl("jdbc:postgresql://localhost/postgres"));
    assertEquals(DBID.HANA.getId(), JdbcUtils.getDbIdFromUrl("jdbc:sap://localhost:30015/"));
    assertEquals(DBID.SAP_DB.getId(), JdbcUtils.getDbIdFromUrl("jdbc:sapdb://127.0.0.1/dummy"));
    assertEquals(DBID.SQL_Anywhere.getId(), JdbcUtils.getDbIdFromUrl("jdbc:sybase:Tds:localhost:2639"));
    assertEquals(DBID.SQL_Anywhere.getId(), JdbcUtils.getDbIdFromUrl("jdbc:sqlanywhere:eng=sqlworkbench;Host=localhost"));
  }
}
