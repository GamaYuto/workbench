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

import java.util.Collections;
import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.IbmDb2Test;

import workbench.db.GenerationOptions;
import workbench.db.SequenceDefinition;
import workbench.db.SequenceReader;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@IbmDb2Test
public class Db2SequenceReaderTest
  extends WbTestCase
{

  public Db2SequenceReaderTest()
  {
    super("Db2SequenceReaderTest");
  }

  @BeforeAll
  public static void setUpClass()
    throws Exception
  {
    Db2TestUtil.initTestCase();
    WbConnection con = Db2TestUtil.getDb2Connection();
    if (con == null) return;

    String schema = Db2TestUtil.getSchemaName();

    String sql =
      "create sequence " + schema + ".wb_sequence_a;\n"+
      "create sequence " + schema + ".wb_sequence_b increment by 2 start with 42;\n"+
      "grant usage on sequence " + schema + ".wb_sequence_b to public;\n"+
      "commit;\n";
    TestUtil.executeScript(con, sql);
  }

  @AfterAll
  public static void tearDownClass()
    throws Exception
  {
    WbConnection con = Db2TestUtil.getDb2Connection();
    if (con == null) return;
    Db2TestUtil.cleanUpTestCase();
  }

  @Test
  public void testGetSequences()
    throws Exception
  {
    WbConnection con = Db2TestUtil.getDb2Connection();
    if (con == null) fail("No connection available");

    SequenceReader reader = con.getMetadata().getSequenceReader();
    assertTrue(reader instanceof Db2SequenceReader);

    String schema = Db2TestUtil.getSchemaName();

    List<SequenceDefinition> seqs = reader.getSequences(null, schema, null);
    Collections.sort(seqs, (SequenceDefinition o1, SequenceDefinition o2) -> o1.getSequenceName().compareToIgnoreCase(o2.getSequenceName()));
    assertNotNull(seqs);
    assertEquals(2, seqs.size());
    assertEquals("WB_SEQUENCE_A", seqs.get(0).getSequenceName());

    String sql = reader.getSequenceSource(seqs.get(1), new GenerationOptions(false, true)).toString();
    String expected =
      "CREATE SEQUENCE " + schema + ".WB_SEQUENCE_B\n" +
      "       START WITH 42\n" +
      "       INCREMENT BY 2\n" +
      "       MINVALUE 42\n" +
      "       NO MAXVALUE\n" +
      "       CACHE 20\n" +
      "       NO CYCLE\n" +
      "       NO ORDER;\n\n" +
      "GRANT USAGE ON WBJUNIT.WB_SEQUENCE_B TO PUBLIC;";
    assertEquals(expected, sql.trim());

    seqs = reader.getSequences(null, schema, "WB_SEQUENCE_A");
    assertNotNull(seqs);
    assertEquals(1, seqs.size());
  }
}
