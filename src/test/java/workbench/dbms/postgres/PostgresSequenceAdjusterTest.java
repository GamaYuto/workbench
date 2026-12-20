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

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.PostgresDbTest;

import workbench.db.DbObjectFinder;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@PostgresDbTest
public class PostgresSequenceAdjusterTest
  extends WbTestCase
{
  private static final String TEST_SCHEMA = "sync_test";
  public PostgresSequenceAdjusterTest()
  {
    super("SequenceSync");
  }

  @BeforeEach
  public void beforeTest()
    throws Exception
  {
    PostgresTestUtil.initTestCase(TEST_SCHEMA);
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    if (con == null) return;

    TestUtil.executeScript(con,
      "CREATE table table_one (id serial not null);\n" +
      "CREATE schema \"other schema\";" +
      "create table \"other schema\".\"table two\" (id serial not null);\n" +
      "COMMIT; \n");
  }

  @AfterEach
  public void afterTest()
    throws Exception
  {
    PostgresTestUtil.cleanUpTestCase();
  }

  @Test
  public void testSyncSequences()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);

    TestUtil.executeScript(con,
      "insert into table_one (id) values (1), (2), (7), (41);\n" +
      "insert into \"other schema\".\"table two\" (id) values (1), (2), (7), (41);\n" +
      "commit;" );

    DbObjectFinder finder = new DbObjectFinder(con);
    TableIdentifier tbl = finder.findTable(new TableIdentifier("table_one"));

    PostgresSequenceAdjuster sync = new PostgresSequenceAdjuster();
    sync.adjustTableSequences(con, tbl, true);
    Number value = (Number)TestUtil.getSingleQueryValue(con, "select nextval(pg_get_serial_sequence('sync_test.table_one', 'id'))");
    assertEquals(42, value.intValue());

    TableIdentifier other = finder.findTable(new TableIdentifier("\"other schema\"", "\"table two\""));
    sync.adjustTableSequences(con, other, true);
    value = (Number)TestUtil.getSingleQueryValue(con, "select nextval(pg_get_serial_sequence('\"other schema\".\"table two\"', 'id'))");
    assertEquals(42, value.intValue());
  }

}
