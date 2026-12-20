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

import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import workbench.WbTestCase;
import workbench.dbms.OracleDbTest;

import workbench.db.TriggerDefinition;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@OracleDbTest
public class OracleTriggerReaderTest
  extends WbTestCase
{

  public OracleTriggerReaderTest()
  {
    super("OracleTriggerReaderTest");
  }

  @AfterAll
  public static void tearDown()
    throws Exception
  {
    OracleTestUtil.cleanUpTestCase();
  }

  @Test
  public void testListTriggers()
    throws SQLException
  {
    WbConnection conn = OracleTestUtil.getOracleConnection();
    assertNotNull(conn, "No Oracle connection available");

    String tableDDL =
      "create table the_table\n" +
      "(\n" +
      "  id integer primary key,\n" +
      "  some_data int, \n" +
      "  updated_at timestamp\n" +
      ")";

    String trgDDL =
        "create or replace trigger the_table_trg\n" +
        "   before update or insert \n" +
        "   on the_table for each row\n" +
        "begin\n" +
        "  :new.updated_at := current_timestamp;\n" +
        "end;\n";

    try (Statement stmt = conn.createStatement();)
    {
      stmt.execute(tableDDL);
      stmt.execute(trgDDL);
    }

    OracleTriggerReader reader = new OracleTriggerReader(conn);
    List<TriggerDefinition> triggers = reader.getTriggerList(null, conn.getCurrentUser(), "THE_TABLE");
    assertEquals(1, triggers.size());
    assertEquals("THE_TABLE_TRG", triggers.get(0).getObjectName());
    assertEquals("THE_TABLE", triggers.get(0).getRelatedTable().getTableName());
  }

}
