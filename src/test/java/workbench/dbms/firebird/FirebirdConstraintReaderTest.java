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
package workbench.dbms.firebird;

import java.util.List;

import workbench.TestUtil;
import workbench.dbms.FirebirdDbTest;

import workbench.db.ConstraintReader;
import workbench.db.ConstraintType;
import workbench.db.ReaderFactory;
import workbench.db.TableConstraint;
import workbench.db.TableDefinition;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@FirebirdDbTest
public class FirebirdConstraintReaderTest
{

  public FirebirdConstraintReaderTest()
  {
  }

  @BeforeAll
  public static void setUpClass()
    throws Exception
  {
    FirebirdTestUtil.initTestCase();
    WbConnection con = FirebirdTestUtil.getFirebirdConnection();
    if (con == null) return;

    String sql = "CREATE TABLE check_test (id integer, constraint positive_id check (id > 42));";
    TestUtil.executeScript(con, sql);
  }

  @AfterAll
  public static void tearDownClass()
    throws Exception
  {
    FirebirdTestUtil.cleanUpTestCase();
  }

  @Test
  public void testReader()
    throws Exception
  {
    WbConnection con = FirebirdTestUtil.getFirebirdConnection();
    assertNotNull(con);

    TableDefinition def = con.getMetadata().getTableDefinition(new TableIdentifier("CHECK_TEST"));
    ConstraintReader reader = ReaderFactory.getConstraintReader(con.getMetadata());
    List<TableConstraint> cons = reader.getTableConstraints(con, def);
    assertNotNull(cons);
    assertEquals(1, cons.size());
    TableConstraint constraint = cons.get(0);
    assertEquals("POSITIVE_ID", constraint.getConstraintName());
    assertEquals("check (id > 42)", constraint.getExpression());
    assertEquals(ConstraintType.Check, constraint.getConstraintType());
    assertEquals("CONSTRAINT POSITIVE_ID check (id > 42)", constraint.getSql());
  }
}
