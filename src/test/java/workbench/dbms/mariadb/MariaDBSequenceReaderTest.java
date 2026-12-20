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
package workbench.dbms.mariadb;

import java.util.List;

import workbench.TestUtil;
import workbench.dbms.MariaDbTest;

import workbench.db.ConnectionMgr;
import workbench.db.DbObject;
import workbench.db.GenerationOptions;
import workbench.db.SequenceReader;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@MariaDbTest
public class MariaDBSequenceReaderTest
{

  @BeforeEach
  public void setup()
    throws Exception
  {
    WbConnection conn = MariaDBTestUtil.getConnection();
    MariaDBTestUtil.reCreateDatabase(conn);
  }

  @AfterAll
  public static void tearDown()
    throws Exception
  {
    ConnectionMgr.getInstance().disconnectAll();
  }

  @Test
  public void testGetSequences()
    throws Exception
  {
    WbConnection conn = MariaDBTestUtil.getConnection();
    assertNotNull(conn);

    String script =
      """
      use %s;
      create sequence seq_one;
      """.formatted(MariaDBTestUtil.getDbName());
    TestUtil.executeScript(conn, script, true);

    SequenceReader reader = conn.getMetadata().getSequenceReader();
    assertTrue(reader instanceof MariaDBSequenceReader);

    List<DbObject> objects = conn.getMetadata().getDbObjectList(null, MariaDBTestUtil.getDbName(), new String[] { "SEQUENCE" });

    assertEquals(1, objects.size());

    DbObject seq = objects.get(0);
    assertEquals("SEQUENCE", seq.getObjectType());
    assertEquals("seq_one", seq.getObjectName());

    String sql = reader.getSequenceSource(seq.getCatalog(), seq.getSchema(), seq.getObjectName(), new GenerationOptions(true, false)).toString();
    assertEquals("CREATE SEQUENCE seq_one;", sql.trim());
  }

}
