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
package workbench.dbms.derby;

import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;

import workbench.db.ConnectionMgr;
import workbench.db.SequenceDefinition;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class DerbySequenceReaderTest
  extends WbTestCase
{

  public DerbySequenceReaderTest()
  {
    super("DerbySequenceReaderTest");
  }

  @AfterEach
  public void tearDown()
  {
    ConnectionMgr.getInstance().disconnectAll();
  }

  @AfterAll
  public static void afterClass()
  {
    DerbyTestUtil.clearProperties();
  }

  @Test
  public void testGetSequences()
    throws Exception
  {
    WbConnection con = DerbyTestUtil.getDerbyConnection(getTestUtil().getBaseDir());
    String sql =
      "create sequence big_seq as bigint;\n" +
      "create sequence seq_one;\n";

    TestUtil.executeScript(con, sql);
    con.commit();

    List<SequenceDefinition> sequences = con.getMetadata().getSequenceReader().getSequences(null, null, "%");
    assertNotNull(sequences);
    assertEquals(2, sequences.size());
    SequenceDefinition seq1 = sequences.get(0);
    assertNotNull(seq1);
    assertEquals("BIG_SEQ", seq1.getSequenceName());

    SequenceDefinition seq2 = sequences.get(1);
    assertNotNull(seq2);
    assertEquals("SEQ_ONE", seq2.getSequenceName());

    CharSequence cs = seq1.getSource(con);
    assertNotNull(cs);
    String expected =
        "CREATE SEQUENCE BIG_SEQ AS BIGINT\n" +
        "        INCREMENT BY 1\n" +
        "        NO MINVALUE\n" +
        "        NO MAXVALUE\n" +
        "        NO CYCLE;";
    assertEquals(expected, cs.toString().trim());
  }

}
