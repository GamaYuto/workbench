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
package workbench.dbms.mysql;

import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.MySQLTest;

import workbench.db.TriggerDefinition;
import workbench.db.TriggerReader;
import workbench.db.TriggerReaderFactory;
import workbench.db.WbConnection;

import workbench.sql.DelimiterDefinition;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@MySQLTest
public class MySQLTriggerReaderTest
  extends WbTestCase
{

  public MySQLTriggerReaderTest()
  {
    super("MySQLTriggerReaderTest");
  }

  @BeforeEach
  public void setup()
    throws Exception
  {
    MySQLTestUtil.initTestcase("MySQLTriggerReaderTest");
  }

  @AfterEach
  public void tearDown()
    throws Exception
  {
    WbConnection con = MySQLTestUtil.getMySQLConnection();
    if (con == null) return;
    TestUtil.executeScript(con, "DROP TABLE one;");
    MySQLTestUtil.cleanUpTestCase();
  }

  @Test
  public void testReadTriggers()
    throws Exception
  {
    WbConnection con = MySQLTestUtil.getMySQLConnection();
    assertNotNull(con);
    if (isBinaryLoggingEnabled(con))
    {
      System.out.println("Can't create a trigger with binary logging enabled");
      return;
    }

    String sql =
      "CREATE TABLE one (id integer, some_value integer);";
    TestUtil.executeScript(con, sql);

    sql =
      "CREATE TRIGGER testref BEFORE INSERT ON one \n" +
      "  FOR EACH ROW BEGIN \n" +
      "    SET NEW.some_value = NEW.id * 42; \n" +
      "  END;\n"+
      "/";
    TestUtil.executeScript(con, sql, DelimiterDefinition.DEFAULT_ORA_DELIMITER);


    TriggerReader reader = TriggerReaderFactory.createReader(con);
    List<TriggerDefinition> list = reader.getTriggerList(null, null, "one");
    assertEquals(1, list.size());
    TriggerDefinition trigger = list.get(0);
    assertEquals("testref", trigger.getObjectName());
    assertEquals("INSERT", trigger.getTriggerEvent());
    assertEquals("BEFORE", trigger.getTriggerType());
  }

  private static boolean isBinaryLoggingEnabled(WbConnection con)
  {
    return TestUtil.getNumberValue(con, "select @@log_bin") == 1;
  }
}
