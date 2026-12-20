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
package workbench.dbms.ibm;

import java.sql.SQLException;
import java.util.Collection;
import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.IbmDb2Test;

import workbench.db.SynonymReader;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@IbmDb2Test
public class Db2SynonymReaderTest
  extends WbTestCase
{

  public Db2SynonymReaderTest()
  {
    super("Db2SynonymReaderTest");
  }

  @BeforeAll
  public static void setUpClass()
    throws Exception
  {
    Db2TestUtil.initTestCase();
    WbConnection con = Db2TestUtil.getDb2Connection();
    if (con == null) return;

    String schema = Db2TestUtil.getSchemaName();

    TestUtil.executeScript(con,
      "CREATE TABLE " + schema + ".person (id integer, firstname varchar(50), lastname varchar(50));\n" +
      "CREATE ALIAS " + schema + ".s_person FOR wbjunit.person;\n" +
      "commit;");
  }

  @AfterAll
  public static void tearDownClass()
    throws Exception
  {
    WbConnection con = Db2TestUtil.getDb2Connection();
    dropObjects(con);
  }

  private static void dropObjects(WbConnection con)
  {
    if (con == null) return;
    try
    {
      TestUtil.executeScript(con,
        "DROP ALIAS wbjunit.s_person;\n" +
        "DROP TABLE wbjunit.person;\n" +
        "commit;");
    }
    catch (SQLException e)
    {
      // ignore
    }
  }

  @Test
  public void testGetSynonymList()
    throws Exception
  {
    WbConnection con = Db2TestUtil.getDb2Connection();
    assertNotNull(con);

    SynonymReader reader = con.getMetadata().getSynonymReader();
    assertNotNull(reader);
    Collection<String> types = con.getMetadata().getObjectTypes();
    assertTrue(types.contains(reader.getSynonymTypeName()));

    List<TableIdentifier> objects = con.getMetadata().getObjectList(null, new String[] { "ALIAS"});
    assertNotNull(objects);
    assertEquals(1, objects.size());
    TableIdentifier syn = objects.get(0);
    assertEquals("ALIAS", syn.getObjectType());

    TableIdentifier table = con.getMetadata().getSynonymTable(syn);
    assertNotNull(table);
    assertEquals("PERSON", table.getTableName());

    String sql = reader.getSynonymSource(con, null, syn.getSchema(), syn.getTableName());

    String schema = Db2TestUtil.getSchemaName();
    String expected = "CREATE OR REPLACE ALIAS " + schema + ".S_PERSON\n   FOR " + schema + ".PERSON;";
    assertEquals(expected, sql.trim());
  }

}
