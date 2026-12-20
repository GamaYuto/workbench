/*
 * This file is part of SQL Workbench/J, https://www.sql-workbench.eu
 *
 * Copyright 2002-2026 Thomas Kellerer.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * You may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */
package workbench.dbms.postgres;

import java.util.List;

import workbench.WbTestCase;
import workbench.dbms.PostgresDbTest;

import workbench.db.DbObject;
import workbench.db.WbConnection;

import workbench.sql.StatementRunner;
import workbench.sql.StatementRunnerResult;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@PostgresDbTest
public class PostgresReadOnlyChangerTest
  extends WbTestCase
{

  public PostgresReadOnlyChangerTest()
  {
    super("readonlytest");
  }

  @AfterEach
  public void tearDown()
  {
    PostgresTestUtil.cleanUpTestCase();
  }

  @Test
  public void testSetReadOnly()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);

    con.setAutoCommit(true);
    PostgresReadOnlyChanger changer = new PostgresReadOnlyChanger();
    changer.setReadOnly(con, true);

    StatementRunner runner = new StatementRunner();
    runner.setConnection(con);
    StatementRunnerResult result = runner.runStatement("create table read_only_test(id int);");
    assertFalse(result.isSuccess());
    assertEquals("25006", result.getErrorDescriptor().getSqlState());

    List<DbObject> objects= con.getMetadata().getDbObjectList("read_only", new String[]{"TABLE"});
    assertTrue(objects.isEmpty());

    con.setAutoCommit(false);
    changer.setReadOnly(con, true);
    result = runner.runStatement("create table read_only_test(id int);");
    assertFalse(result.isSuccess());
    assertEquals("25006", result.getErrorDescriptor().getSqlState());
    con.rollbackSilently();
  }

}
