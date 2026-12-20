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
package workbench.dbms.hsqldb;

import workbench.TestUtil;
import workbench.WbTestCase;

import workbench.db.DbObjectFinder;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class HsqlSequenceAdjusterTest
  extends WbTestCase
{
  public HsqlSequenceAdjusterTest()
  {
    super("SequenceSync");
  }

  @Test
  public void testIdentitySync()
    throws Exception
  {
    TestUtil util = getTestUtil();
    WbConnection con = util.getHSQLConnection("seq_test");

    TestUtil.executeScript(con,
      "create table table_one (id identity not null);\n" +
      "insert into table_one (id) values (1), (2), (7), (41);\n" +
      "commit;" );

    TableIdentifier tbl = new DbObjectFinder(con).findTable(new TableIdentifier("table_one"));

    HsqlSequenceAdjuster sync = new HsqlSequenceAdjuster();
    sync.adjustTableSequences(con, tbl, true);

    TestUtil.executeScript(con,
      "insert into table_one (id) values (default);\n" +
      "commit;" );

    Number value = (Number)TestUtil.getSingleQueryValue(con, "select max(id) from table_one");
    assertEquals(42, value.intValue());
  }

}
