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

import workbench.db.ConnectionMgr;
import workbench.db.WbConnection;

import workbench.sql.StatementRunnerResult;

import workbench.util.FileUtil;
import workbench.util.WbFile;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class WbGenInsertTest
  extends WbTestCase
{

  public WbGenInsertTest()
  {
    super("GenerateInsert");
  }

  @AfterEach
  public void tearDown()
  {
    ConnectionMgr.getInstance().disconnectAll();
  }

  @Test
  public void testExecute()
    throws Exception
  {
    TestUtil util = getTestUtil();
    WbConnection conn = util.getConnection();

    String sql =
      """
      create table customer (cust_id integer not null primary key);
      create table orders (order_id integer not null primary key, cust_id integer not null references customer);
      create table order_item (item_id integer not null primary key, order_id integer not null references orders, currency_id integer not null);
      commit;
      """;
    TestUtil.executeScript(conn, sql);

    WbGenInsert genInsert = new WbGenInsert();
    genInsert.setConnection(conn);
    StatementRunnerResult result = genInsert.execute(genInsert.getVerb() + " -tables=customer,orders,order_item -fullInsert=true");
    assertTrue(result.isSuccess());
    String script = result.getMessages().toString();
    String expected =
      """
      INSERT INTO CUSTOMER
        (CUST_ID)
      VALUES
        (CUST_ID_value);

      INSERT INTO ORDERS
        (ORDER_ID, CUST_ID)
      VALUES
        (ORDER_ID_value, CUST_ID_value);

      INSERT INTO ORDER_ITEM
        (ITEM_ID, ORDER_ID, CURRENCY_ID)
      VALUES
        (ITEM_ID_value, ORDER_ID_value, CURRENCY_ID_value);""";
    script = script.replace("\r\n", "\n").trim();
//    System.out.println("--- expected ---\n" + script + "--- result ---\n"  + script.trim());
    assertEquals(expected, script);

    WbFile out = new WbFile(util.getBaseDir(), "insert_test.sql");

    result = genInsert.execute(genInsert.getVerb() + " -tables=customer,orders,order_item -fullInsert=true -file=\"" + out.getFullPath() + "\" ");
    assertTrue(result.isSuccess());
    assertTrue(out.exists());

    script = FileUtil.readFile(out, "UTF-8");
    script = script.replace("\r\n", "\n").trim();
    assertEquals(expected, script);

    result = genInsert.execute(genInsert.getVerb() + " -tables=order_item -retrieveFKParents=true");
    assertTrue(result.isSuccess());
    script = result.getMessages().toString();
    System.out.println(script);
    assertTrue(script.contains("PUBLIC.CUSTOMER"));
    assertTrue(script.contains("PUBLIC.ORDERS"));
    assertTrue(script.contains("PUBLIC.ORDER_ITEM"));
  }

  @Test
  public void testIsWbCommand()
  {
    WbGenInsert genInsert = new WbGenInsert();
    assertTrue(genInsert.isWbCommand());
  }

}
