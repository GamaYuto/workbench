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

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.OracleDbTest;

import workbench.db.DbObjectFinder;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import workbench.storage.DataStore;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@OracleDbTest
public class OracleFKHandlerTest
  extends WbTestCase
{

  public OracleFKHandlerTest()
  {
    super("OracleFKHandlerTest");
  }

  @AfterAll
  public static void tearDown()
    throws Exception
  {
    OracleTestUtil.cleanUpTestCase();
  }

  @Test
  public void testDeferrable()
    throws SQLException
  {
    WbConnection conn = OracleTestUtil.getOracleConnection();
    assertNotNull(conn);

    OracleFKHandler fkHandler = new OracleFKHandler(conn);
    String create =
      """
      create table parent (id integer not null primary key);
      create table child_deferred (id integer not null primary key, pid integer not null,
       constraint fk_aaa foreign key (pid) references parent (id) deferrable initially deferred);
      create table child_immediate (id integer not null primary key, pid integer not null,
       constraint fk_bbb foreign key (pid) references parent (id) deferrable initially immediate);
      create table child_not_deferred (id integer not null primary key, pid integer not null,
       constraint fk_ccc foreign key (pid) references parent (id));
      """;

    TestUtil.executeScript(conn, create);

    TableIdentifier parent = new DbObjectFinder(conn).findTable(new TableIdentifier("PARENt"));

    DataStore fklist = fkHandler.getReferencedBy(parent);
    assertNotNull(fklist);
    assertEquals(3, fklist.getRowCount());

    fklist.sortByColumn(0, true);
//    DataStorePrinter printer = new DataStorePrinter(fklist);
//    printer.printTo(System.out);

    String deferrable = fklist.getValueAsString(0, "DEFERRABLE");
    assertEquals("INITIALLY DEFERRED", deferrable);

    deferrable = fklist.getValueAsString(1, "DEFERRABLE");
    assertEquals("INITIALLY IMMEDIATE", deferrable);

    deferrable = fklist.getValueAsString(2, "DEFERRABLE");
    assertEquals("NOT DEFERRABLE", deferrable);

    String enabled = fklist.getValueAsString(2, "ENABLED");
    assertEquals("YES", enabled);

    String validated = fklist.getValueAsString(2, "VALIDATED");
    assertEquals("YES", validated);
    OracleTestUtil.cleanUpTestCase();
  }

}
