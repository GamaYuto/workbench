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
package workbench.dbms.postgres;

import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.PostgresDbTest;

import workbench.db.DbObject;
import workbench.db.GenerationOptions;
import workbench.db.JdbcUtils;
import workbench.db.SequenceDefinition;
import workbench.db.SequenceReader;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@PostgresDbTest
public class PostgresSequenceReaderTest
  extends WbTestCase
{
  public PostgresSequenceReaderTest()
  {
    super("PostgresSequenceReaderTest");
  }

  @AfterEach
  public void cleanup()
    throws Exception
  {
    PostgresTestUtil.cleanUpTestCase();
  }

  @Test
  public void testQuotedIdentifier()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con, "No PostgreSQL connection available");

    TestUtil.executeScript(con,
      """
      CREATE SEQUENCE "Seq_One";
      COMMIT;
      """);

    SequenceReader reader = con.getMetadata().getSequenceReader();
    assertTrue(reader instanceof PostgresSequenceReader);

    List<DbObject> objects = con.getMetadata().getDbObjectList(null, null, "public", new String[] { "SEQUENCE" });

    assertEquals(1, objects.size());
    assertEquals("Seq_One", objects.get(0).getObjectName());
  }

  @Test
  public void retrieveSequences()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con, "No PostgreSQL connection available");

    TestUtil.executeScript(con,
      """
      CREATE SEQUENCE seq_one;
      CREATE SEQUENCE seq_two cache 25 minvalue 100 increment by 10;
      CREATE TABLE seq_table (id integer);
      ALTER SEQUENCE seq_one OWNED BY seq_table.id;
      COMMIT;
      """);

    SequenceReader reader = con.getMetadata().getSequenceReader();
    assertTrue(reader instanceof PostgresSequenceReader);

    List<DbObject> objects = con.getMetadata().getDbObjectList(null, null, "public", new String[] { "SEQUENCE" });
    assertEquals(2, objects.size());
    DbObject seq = objects.get(0);
    assertEquals("SEQUENCE", seq.getObjectType());

    String sql = reader.getSequenceSource((SequenceDefinition)seq, new GenerationOptions(true, false)).toString();
    String expected =
      """
      CREATE SEQUENCE IF NOT EXISTS seq_one
             INCREMENT BY 1
             MINVALUE 1
             CACHE 1
             NO CYCLE
             OWNED BY seq_table.id;""";
    if (!JdbcUtils.hasMinimumServerVersion(con, "9.5"))
    {
      expected = expected.replace("IF NOT EXISTS ", "");
    }
//    System.out.println(sql + "\n-------------\n" + expected);

    assertEquals(expected, sql.trim());

    seq = objects.get(1);
    sql = seq.getSource(con).toString();
//    System.out.println(sql);
    expected =
      """
      CREATE SEQUENCE IF NOT EXISTS seq_two
             INCREMENT BY 10
             MINVALUE 100
             CACHE 25
             NO CYCLE;""";
    if (!JdbcUtils.hasMinimumServerVersion(con, "9.5"))
    {
      expected = expected.replace("IF NOT EXISTS ", "");
    }
    assertEquals(expected, sql.trim());
  }

}
