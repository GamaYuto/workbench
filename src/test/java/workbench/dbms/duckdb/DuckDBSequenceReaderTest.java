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
package workbench.dbms.duckdb;

import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;

import workbench.db.SequenceDefinition;
import workbench.db.WbConnection;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class DuckDBSequenceReaderTest
  extends WbTestCase
{

  public DuckDBSequenceReaderTest()
  {
    super("DuckDBSequenceReaderTest");
  }

  @Test
  public void testGetSequences()
    throws Exception
  {
    WbConnection conn = DuckDbTestUtil.getDuckConnection();
    assertNotNull(conn);

    TestUtil.executeScript(conn,
      """
      create sequence seq1;
      create sequence main.seq2 increment 2 start with 42 minvalue 10 maxvalue 100000 cycle;
      """);

    DuckDBSequenceReader reader = new DuckDBSequenceReader(conn);
    List<SequenceDefinition> sequences = reader.getSequences(null, null, "seq%");
    assertEquals(2, sequences.size());
    String expected1 =
      """
      CREATE SEQUENCE main.seq1;""";
    String expected2 =
      """
      CREATE SEQUENCE main.seq2
             INCREMENT BY 2
             START WITH 42
             MINVALUE 10
             MAXVALUE 100000
             CYCLE;""";
    String source1 = sequences.get(0).getSource(conn).toString().trim();
//    System.out.println(expected1 + "\n*********\n" + source1);
    assertEquals(expected1, source1);

    String source2 = sequences.get(1).getSource(conn).toString().trim();
//    System.out.println(expected2 + "\n*********\n" + source2);
    assertEquals(expected2, source2);
  }

}
