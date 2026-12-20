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
package workbench.db.datacopy;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import workbench.TestUtil;
import workbench.WbTestCase;

import workbench.db.ColumnIdentifier;
import workbench.db.ConnectionMgr;
import workbench.db.DbObjectFinder;
import workbench.db.DropType;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;;

public class DataCopierTest
  extends WbTestCase
{
  public DataCopierTest()
  {
    super("DataCopierTest");
  }

  @AfterAll
  public static void tearDownClass()
    throws Exception
  {
    ConnectionMgr.getInstance().disconnectAll();
  }


  @Test
  public void testCopyFromTable()
    throws Exception
  {
    TestUtil testUtil = getTestUtil();
    WbConnection conn = testUtil.getConnection();

    TestUtil.executeScript(conn,
      """
      create table source_table (val integer primary key);
      create table target_table (val integer primary key);
      insert into source_table values (1),(2),(3);
      commit;
      """);

    DataCopier copier = new DataCopier();

    DbObjectFinder finder = new DbObjectFinder(conn);
    TableIdentifier source = finder.findObject(new TableIdentifier("source_table"));
    TableIdentifier target = finder.findObject(new TableIdentifier("target_table"));

    Map<String, String> mapping = new HashMap<>();
    mapping.put("val", "val");
    copier.copyFromTable(conn, conn, source, target, mapping, null, null, DropType.none, false, true);
    copier.startCopy();
    Number count = TestUtil.getNumberValue(conn, "select count(*) from target_table");
    assertEquals(3, count.intValue());
  }

  @Test
  public void testCopyFromQuery()
    throws Exception
  {
    TestUtil testUtil = getTestUtil();
    WbConnection conn = testUtil.getConnection();

    TestUtil.executeScript(conn,
      """
      create table source_table (val integer primary key);
      create table target_table (val integer primary key);
      insert into source_table values (1),(2),(3);
      commit;
      """);

    DataCopier copier = new DataCopier();

    DbObjectFinder finder = new DbObjectFinder(conn);
    TableIdentifier source = finder.findObject(new TableIdentifier("source_table"));
    TableIdentifier target = finder.findObject(new TableIdentifier("target_table"));

    List<ColumnIdentifier> columns = conn.getMetadata().getTableDefinition(source).getColumns();
    copier.copyFromQuery(conn, conn, "select val from source_table", target, columns, null, DropType.none, false, true);
    copier.startCopy();
    Number count = TestUtil.getNumberValue(conn, "select count(*) from target_table");
    assertEquals(3, count.intValue());
  }


}
