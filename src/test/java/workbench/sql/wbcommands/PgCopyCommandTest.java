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
package workbench.sql.wbcommands;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.PostgresDbTest;
import workbench.dbms.postgres.PostgresTestUtil;

import workbench.db.WbConnection;

import workbench.storage.DataStore;

import workbench.sql.StatementRunner;
import workbench.sql.StatementRunnerResult;
import workbench.sql.parser.ParserType;
import workbench.sql.parser.ScriptParser;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static workbench.dbms.postgres.PostgresTestUtil.*;

@PostgresDbTest
public class PgCopyCommandTest
  extends WbTestCase
{

  public PgCopyCommandTest()
  {
    super("PgCopyCommandTest");
  }

  @BeforeEach
  public void setUp()
    throws Exception
  {
    WbConnection con = getPostgresConnection();
    dropAllObjects(con);
  }

  @AfterEach
  public void tearDown()
    throws Exception
  {
    PostgresTestUtil.cleanUpTestCase();
  }

  @Test
  public void testEmptyCopy()
    throws Exception
  {
    WbConnection conn = PostgresTestUtil.getPostgresConnection();
    assertNotNull(conn);

    TestUtil.executeScript(conn,
      """
      create table person (id integer, firstname text, lastname text);
      commit;""");

    String copy =
      """
      copy person (id, firstname, lastname) from stdin with (format csv, delimiter ',');
      \\.
      commit;""";

    ScriptParser parser = new ScriptParser(ParserType.Postgres);
    parser.setScript(copy);
    String copySQL = parser.getCommand(0);

    StatementRunner runner = new StatementRunner();
    runner.setConnection(conn);
    StatementRunnerResult result = runner.runStatement(copySQL);
    assertTrue(result.isSuccess());

    int count = TestUtil.getNumberValue(conn, "select count(*) from person");
    assertEquals(0,count);
  }


  @Test
  public void testCopyFrom()
    throws Exception
  {
    WbConnection conn = PostgresTestUtil.getPostgresConnection();
    assertNotNull(conn);

    TestUtil.executeScript(conn,
      """
      create table person (id integer, firstname text, lastname text);
      commit;""");

    String copy =
      """
      copy person (id, firstname, lastname) from stdin with (format csv, delimiter ',');
      1,Arthur,Dent
      2,Ford,Prefect
      \\.
      commit;""";

    // this tests the parser to strip the ending \. from the command
    ScriptParser parser = new ScriptParser(ParserType.Postgres);
    parser.setScript(copy);
    String parsedSql = parser.getCommand(0);
    assertTrue(parsedSql.endsWith("Prefect"));

    assertEquals("commit", parser.getCommand(1));

    // PgCopyCommand needs a StatementRunner reference
    // so run this statement through one
    StatementRunner runner = new StatementRunner();
    runner.setConnection(conn);
    StatementRunnerResult result = runner.runStatement(parsedSql);
    assertTrue(result.isSuccess());

    int count = TestUtil.getNumberValue(conn, "select count(*) from person");
    assertEquals(2,count);

    String name = (String)TestUtil.getSingleQueryValue(conn, "select firstname from person where id = 1");
    assertEquals("Arthur", name);
  }

  @Test
  public void testCopyTo()
    throws Exception
  {
    WbConnection conn = PostgresTestUtil.getPostgresConnection();
    assertNotNull(conn);

    TestUtil.executeScript(conn,
      """
      create table person (id integer, firstname text, lastname text);
      insert into person values (1, 'Arthur', 'Dent'), (2, 'Ford', 'Prefect');
      commit;""");

    String copy = "copy person (id, firstname, lastname) to stdout with (format csv, delimiter ',');";

    // PgCopyCommand needs a StatementRunner reference
    // so run this statement through one
    StatementRunner runner = new StatementRunner();
    runner.setConnection(conn);
    StatementRunnerResult result = runner.runStatement(copy);
    assertTrue(result.isSuccess());

    assertEquals(1, result.getDataStores().size());
    DataStore ds = result.getDataStores().get(0);
    assertNotNull(ds);
    assertEquals(2, ds.getRowCount());

    assertEquals("1,Arthur,Dent", ds.getValueAsString(0, 0));
    assertEquals("2,Ford,Prefect", ds.getValueAsString(1, 0));
  }

}
