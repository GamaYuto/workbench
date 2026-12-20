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

import java.sql.Types;
import java.util.Collections;
import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.OracleDbTest;

import workbench.db.ColumnIdentifier;
import workbench.db.ConstraintType;
import workbench.db.DbObjectFinder;
import workbench.db.TableConstraint;
import workbench.db.TableDefinition;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@OracleDbTest
public class OracleConstraintReaderTest
  extends WbTestCase
{
  private static final String TEST_ID = "oraconstraints";

  public OracleConstraintReaderTest()
  {
    super(TEST_ID);
  }

  @BeforeEach
  public void setUp()
    throws Exception
  {
    OracleTestUtil.initTestCase();
  }

  @AfterEach
  public void cleanup()
    throws Exception
  {
    OracleTestUtil.cleanUpTestCase();
  }

  @Test
  public void testConstraintReader()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con);

    String sql =
      """
      create table person
      (
        id integer,
        data clob check (data is json),
        constraint positive_id check (id > 0)
      );
      """;
    TestUtil.executeScript(con, sql);

    TableDefinition def = con.getMetadata().getTableDefinition(new TableIdentifier("PERSON"));
    OracleConstraintReader reader = new OracleConstraintReader(con.getDbId());
    List<TableConstraint> cons = reader.getTableConstraints(con, def);
    assertNotNull(cons);
    assertEquals(2, cons.size());
    TableConstraint isJson = cons.get(0);
    assertEquals("(data is json)", isJson.getExpression());
    assertEquals("CHECK (data is json)", isJson.getSql());

    TableConstraint positiveCheck = cons.get(1);
    assertEquals("POSITIVE_ID", positiveCheck.getConstraintName());
    assertEquals("(id > 0)", positiveCheck.getExpression());
    assertEquals("CONSTRAINT POSITIVE_ID CHECK (id > 0)", positiveCheck.getSql());
    assertEquals(ConstraintType.Check, positiveCheck.getConstraintType());
  }

  @Test
  public void testNNConstraint()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con);

    String sql =
      """
      create table foo1 (id1 integer not null);
      create table foo2 (id2 integer constraint id2_not_null not null);
      create table foo3 (id3 integer check (id3 is not null));
      create table foo4 (id4 integer constraint id4_not_null check (id4 is not null));
      """;
    TestUtil.executeScript(con, sql);

    DbObjectFinder finder = new DbObjectFinder(con);
    TableIdentifier tbl = finder.findTable(new TableIdentifier("FOO1"));
    String source = tbl.getSource(con).toString();
//    System.out.println(source);
    assertTrue(source.contains("ID1  NUMBER   NOT NULL"));

    tbl = finder.findTable(new TableIdentifier("FOO2"));
    source = tbl.getSource(con).toString();
//    System.out.println(source);
    assertTrue(source.contains("ID2  NUMBER   CONSTRAINT ID2_NOT_NULL NOT NULL"));

    tbl = finder.findTable(new TableIdentifier("FOO3"));
    source = tbl.getSource(con).toString();
//    System.out.println(source);
    assertTrue(source.contains("ID3  NUMBER   CHECK (id3 is not null)"));

    tbl = finder.findTable(new TableIdentifier("FOO4"));
    source = tbl.getSource(con).toString();
//    System.out.println(source);
    assertTrue(source.contains("ID4  NUMBER   CONSTRAINT ID4_NOT_NULL CHECK (id4 is not null)"));
  }

  @Test
  public void testIsDefaultNNConstraint()
  {
    OracleConstraintReader instance = new OracleConstraintReader("oracle");
    String definition = "\"MY_COL\" IS NOT NULL";
    ColumnIdentifier myCol = new ColumnIdentifier("MY_COL", Types.VARCHAR);
    myCol.setIsNullable(false);

    List<ColumnIdentifier> cols =  Collections.singletonList(myCol);

    boolean shouldHide = instance.hideNNConstraint("SYS_C0013077", definition, cols);
    assertTrue(shouldHide);

    definition = "\"MY_COL\" IS NOT NULL OR COL2 IS NOT NULL";
    shouldHide = instance.hideNNConstraint("chk_cols", definition, cols);
    assertFalse(shouldHide);
  }

}
