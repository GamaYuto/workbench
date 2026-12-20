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

import workbench.db.BaseObjectType;
import workbench.db.ColumnIdentifier;
import workbench.db.DbObject;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@PostgresDbTest
public class PostgresTypeReaderTest
  extends WbTestCase
{

  private static final String TEST_ID = "typereader";

  public PostgresTypeReaderTest()
  {
    super(TEST_ID);
  }

  @BeforeAll
  public static void setUpClass()
    throws Exception
  {
    PostgresTestUtil.initTestCase(TEST_ID);
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    if (con == null) return;

    String sql =
      """
      CREATE TYPE address_type AS (city varchar(100), street varchar(50), zipcode varchar(10));
      comment on type address_type is 'a single address';
      comment on column address_type.city is 'the city';
      commit;
      """;
    TestUtil.executeScript(con, sql);
  }

  @AfterAll
  public static void tearDownClass()
    throws Exception
  {
    PostgresTestUtil.cleanUpTestCase();
  }

  @Test
  public void testGetTypes()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);

    List<DbObject> types = con.getMetadata().getDbObjectList("%", TEST_ID, new String[] { "TYPE" });
    assertNotNull(types);
    assertEquals(1, types.size());
    DbObject dbo = types.get(0);
    assertEquals("address_type", dbo.getObjectName());
    assertEquals("TYPE", dbo.getObjectType());
//    assertEquals("a single address", tbl.getComment());

    PostgresTypeReader reader = new PostgresTypeReader();
    BaseObjectType type = reader.getObjectDefinition(con, dbo);
    assertNotNull(type);
    List<ColumnIdentifier> cols = type.getAttributes();
    assertNotNull(cols);
    assertEquals(3, cols.size());
    assertEquals("TYPE", type.getObjectType());
    assertEquals("a single address", type.getComment());

    ColumnIdentifier city = cols.get(0);
    assertEquals("city", city.getColumnName());
    assertEquals("varchar(100)", city.getDbmsType());
    assertEquals("the city", city.getComment());

    ColumnIdentifier street = cols.get(1);
    assertEquals("street", street.getColumnName());
    assertEquals("varchar(50)", street.getDbmsType());

    String sql = reader.getObjectSource(con, type);
    assertTrue(sql.startsWith("CREATE TYPE address_type AS"));
    assertTrue(sql.contains("city "));
    assertTrue(sql.contains("street "));
    assertTrue(sql.contains("zipcode "));
    assertTrue(sql.contains("COMMENT ON TYPE address_type IS 'a single address'"));
    assertTrue(sql.contains("COMMENT ON COLUMN address_type.city IS 'the city'"));
  }

}
