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

import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;

import workbench.db.ConnectionMgr;
import workbench.db.SequenceDefinition;
import workbench.db.SequenceReader;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class HsqlSequenceReaderTest
  extends WbTestCase
{

  public HsqlSequenceReaderTest()
  {
    super("HsqlSequenceReaderTest");
  }

  @AfterAll
  public static void tearDownClass()
    throws Exception
  {
    ConnectionMgr.getInstance().disconnectAll();
  }

  @Test
  public void testReader()
    throws Exception
  {
    TestUtil util = getTestUtil();
    WbConnection con = util.getHSQLConnection("sequence_test");
    TestUtil.executeScript(con,
      "create sequence aaa_sequence as bigint start with 42;\n" +
      "create sequence bbb_sequence start with 12 increment by 5;\n");
    SequenceReader reader = con.getMetadata().getSequenceReader();
    assertTrue(reader instanceof HsqlSequenceReader);
    List<SequenceDefinition> sequences = reader.getSequences(null, "PUBLIC", null);
    assertNotNull(sequences);
    assertEquals(2, sequences.size());

    SequenceDefinition one = sequences.get(0);
    assertEquals("AAA_SEQUENCE", one.getSequenceName());
    String sql = one.getSource().toString();
    assertTrue(sql.contains("AS BIGINT"));
    assertTrue(sql.contains("START WITH 42"));

    SequenceDefinition two = sequences.get(1);
    assertEquals("BBB_SEQUENCE", two.getSequenceName());
    sql = two.getSource().toString();
    assertTrue(!sql.contains("AS BIGINT"));
    assertTrue(sql.contains("START WITH 12"));
    assertTrue(sql.contains("INCREMENT BY 5"));

    // Since 2.0 there is a system sequence in the schema "SYSTEM_LOBS", so without a schema
    // we expect three sequences in the list.
    sequences = reader.getSequences(null, null, null);
    assertEquals(3, sequences.size());
  }

}
