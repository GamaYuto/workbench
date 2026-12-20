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

import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@FirebirdDbTest
public class FirebirdSequenceReaderTest
{

  public FirebirdSequenceReaderTest()
  {
  }

  @BeforeAll
  public static void setUp()
    throws Exception
  {
    FirebirdTestUtil.initTestCase();
    WbConnection con = FirebirdTestUtil.getFirebirdConnection();
    if (con == null) return;

    TestUtil.executeScript(con, "CREATE SEQUENCE seq_one;");
  }

  @AfterAll
  public static void tearDown()
    throws Exception
  {
    FirebirdTestUtil.cleanUpTestCase();
  }

  @Test
  public void retrieveSequences()
    throws Exception
  {
    WbConnection con = FirebirdTestUtil.getFirebirdConnection();
    assertNotNull(con);

    List<TableIdentifier> objects = con.getMetadata().getObjectList(null, new String[] { "SEQUENCE" });
    assertEquals(1, objects.size());
    TableIdentifier seq = objects.get(0);
    assertEquals("SEQUENCE", seq.getObjectType());
    String sql = seq.getSource(con).toString();
    String expected = "CREATE SEQUENCE SEQ_ONE;";
    assertEquals(expected, sql.trim());
  }

}
