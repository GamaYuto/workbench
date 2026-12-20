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

import workbench.db.ConnectionMgr;
import workbench.db.DefaultTransactionChecker;
import workbench.db.TransactionChecker;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@PostgresDbTest
public class PostgresTransactionCheckerTest
  extends WbTestCase
{

  private static final String TEST_ID = "transactionchecker";

  public PostgresTransactionCheckerTest()
  {
    super("PostgresTransactionCheckerTest");
  }

  @BeforeEach
  public void setUpClass()
    throws Exception
  {
    PostgresTestUtil.initTestCase(TEST_ID);
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    if (con == null) return;
    TestUtil.executeScript(con, "create table t (id integer);\n" +
      "commit;\n");
  }

  @AfterEach
  public void tearDownClass()
    throws Exception
  {
    PostgresTestUtil.cleanUpTestCase();
  }

  @Test
  public void testChecker()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);

    try
    {
      con.getProfile().setDetectOpenTransaction(true);
      TransactionChecker checker = con.getTransactionChecker();
      assertFalse(checker == TransactionChecker.NO_CHECK);
      assertTrue(checker instanceof DefaultTransactionChecker);

      assertFalse(checker.hasUncommittedChanges(con));

      TestUtil.executeScript(con, "insert into t values (42);");
      assertTrue(checker.hasUncommittedChanges(con));

      TestUtil.executeScript(con, "commit;");
      assertFalse(checker.hasUncommittedChanges(con));
    }
    finally
    {
      ConnectionMgr.getInstance().disconnectAll();
    }
  }


}
