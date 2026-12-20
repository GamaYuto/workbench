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

import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.OracleDbTest;

import workbench.db.DbObjectFinder;
import workbench.db.IndexDefinition;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;
import workbench.db.report.SchemaReporter;

import workbench.util.CollectionUtil;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@OracleDbTest
public class OracleUniqueConstraintReaderTest
  extends WbTestCase
{
  public OracleUniqueConstraintReaderTest()
  {
    super("OracleUniqueConstraintReaderTest");
  }

  @BeforeAll
  public static void setUpClass()
    throws Exception
  {
    OracleTestUtil.initTestCase();
    WbConnection conn = OracleTestUtil.getOracleConnection();
    if (conn == null) return;

    String sql =
      "CREATE TABLE parent \n" +
      "( \n" +
      "   id          integer    NOT NULL PRIMARY KEY, \n" +
      "   unique_id1  integer, \n" +
      "   unique_id2  integer \n" +
      "); \n" +
      "ALTER TABLE parent \n" +
      "   ADD CONSTRAINT uk_id1_id2 UNIQUE (unique_id1, unique_id2); \n" +
      " \n" +
      " \n" +
      "COMMIT;";
    TestUtil.executeScript(conn, sql);
  }

  @AfterAll
  public static void tearDownClass()
    throws Exception
  {
    OracleTestUtil.cleanUpTestCase();
  }

  @Test
  public void testProcessIndexList()
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con, "Oracle not available");

    TableIdentifier parent = new DbObjectFinder(con).findObject(new TableIdentifier("PARENT"));
    List<IndexDefinition> indexList = con.getMetadata().getIndexReader().getTableIndexList(parent, true);

    boolean foundConstraint = false;
    for (IndexDefinition idx : indexList)
    {
      if (idx.getName().equals("UK_ID1_ID2"))
      {
        assertTrue(idx.isUniqueConstraint());
        assertEquals("UK_ID1_ID2", idx.getUniqueConstraintName());
        foundConstraint = true;
      }
    }
    assertTrue(foundConstraint);
  }

  @Test
  public void testSchemaReport()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con, "Oracle not available");

    SchemaReporter reporter = new SchemaReporter(con);
    TableIdentifier parent = new DbObjectFinder(con).findObject(new TableIdentifier("PARENT"));
    reporter.setObjectList(CollectionUtil.arrayList(parent));
    String xml = reporter.getXml();
//    System.out.println(xml);

    String count = TestUtil.getXPathValue(xml, "count(/schema-report/table-def)");
    assertEquals("1", count);
    count = TestUtil.getXPathValue(xml, "count(/schema-report/table-def[@name='PARENT']/index-def)");
    assertEquals("2", count);
    String constraint = TestUtil.getXPathValue(xml, "/schema-report/table-def[@name='PARENT']/index-def[name='UK_ID1_ID2']/constraint-name/text()");

    assertEquals("UK_ID1_ID2", constraint);
  }

}
