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

import workbench.db.JdbcUtils;
import workbench.db.TriggerDefinition;
import workbench.db.TriggerReader;
import workbench.db.TriggerReaderFactory;
import workbench.db.WbConnection;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@PostgresDbTest
public class PostgresTriggerReaderTest
  extends WbTestCase
{
  private static final String TEST_SCHEMA = "trgreadertest";

  public PostgresTriggerReaderTest()
  {
    super("PostgresTriggerReaderTest");
  }

  @BeforeEach
  public void setup()
    throws Exception
  {
    PostgresTestUtil.initTestCase(TEST_SCHEMA);
  }

  @Test
  public void testGetDependentSource()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);

    String sql =
      """
      create table some_table (id integer, some_data varchar(100));

      CREATE OR REPLACE FUNCTION my_trigger_func()
      RETURNS trigger AS
      $body$
      BEGIN
          if new.comment IS NULL then
              new.comment = 'n/a';
          end if;
          RETURN NEW;
      END;
      $body$
      LANGUAGE plpgsql;

      CREATE TRIGGER some_trg BEFORE UPDATE ON some_table
          FOR EACH ROW EXECUTE PROCEDURE my_trigger_func();
      commit;
      """;

    TestUtil.executeScript(con, sql);

    TriggerReader reader = TriggerReaderFactory.createReader(con);
    assertTrue(reader instanceof PostgresTriggerReader);
    List<TriggerDefinition> triggers = reader.getTriggerList(null, TEST_SCHEMA, "some_table");
    assertEquals(1, triggers.size());

    TriggerDefinition trg = triggers.get(0);
    assertEquals("some_trg", trg.getObjectName());

    String source = trg.getSource(con, false).toString();
    assertTrue(source.startsWith("CREATE TRIGGER some_trg"));

    source = reader.getDependentSource(null, TEST_SCHEMA, trg.getObjectName(), trg.getRelatedTable()).toString();
    assertNotNull(source);
    assertTrue(source.contains("CREATE OR REPLACE FUNCTION trgreadertest.my_trigger_func()"));
  }

  @Test
  public void testMultiTrigger()
    throws Exception
  {
    String sql =
      """
      create schema s1;
      create schema s2;
      create schema f1;
      create table s1.t1(id int);
      create table s2.t2(id int);

      CREATE OR REPLACE FUNCTION f1.some_trigger_func()
      RETURNS trigger AS
      $body$
      BEGIN
          RETURN NEW;
      END;
      $body$
      LANGUAGE plpgsql;

      CREATE TRIGGER some_trg BEFORE UPDATE ON s1.t1
          FOR EACH ROW EXECUTE PROCEDURE f1.some_trigger_func();
      CREATE TRIGGER some_trg BEFORE UPDATE ON s2.t2
          FOR EACH ROW EXECUTE PROCEDURE f1.some_trigger_func();
      commit;
      """;

    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);

    TestUtil.executeScript(con, sql);

    TriggerReader reader = TriggerReaderFactory.createReader(con);

    List<TriggerDefinition> t1Triggers = reader.getTriggerList(null, "s1", "t1");
    assertEquals(1, t1Triggers.size());
    String src1 = reader.getTriggerSource(t1Triggers.get(0), false);
    String expected1 =
      """
      CREATE TRIGGER some_trg BEFORE UPDATE
        ON s1.t1 FOR EACH ROW
        EXECUTE FUNCTION f1.some_trigger_func();""";

    if (!JdbcUtils.hasMinimumServerVersion(con, "12"))
    {
      expected1 = expected1.replace("EXECUTE FUNCTION", "EXECUTE PROCEDURE");
    }
    assertEquals(expected1, src1);

    List<TriggerDefinition> t2Triggers = reader.getTriggerList(null, "s2", "t2");
    assertEquals(1, t2Triggers.size());
    String src2 = reader.getTriggerSource(t2Triggers.get(0), false);
    String expected2 =
      """
      CREATE TRIGGER some_trg BEFORE UPDATE
        ON s2.t2 FOR EACH ROW
        EXECUTE FUNCTION f1.some_trigger_func();""";
    if (!JdbcUtils.hasMinimumServerVersion(con, "12"))
    {
      expected2 = expected2.replace("EXECUTE FUNCTION", "EXECUTE PROCEDURE");
    }
    assertEquals(expected2, src2);
  }

  @Test
  public void testTriggerOnPartitionedTable()
    throws Exception
  {
    String sql =
      """
      create table pt (id integer) partition by list (id);
      create table p_1 partition of pt for values in (1);
      create table p_2 partition of pt for values in (2);
      create table p_3 partition of pt for values in (3);

      CREATE OR REPLACE FUNCTION some_trigger_func()
      RETURNS trigger AS
      $body$
      BEGIN
          RETURN NEW;
      END;
      $body$
      LANGUAGE plpgsql;

      CREATE TRIGGER some_trg BEFORE UPDATE ON pt
        FOR EACH ROW EXECUTE PROCEDURE some_trigger_func();
      commit;
      """;

    WbConnection con = PostgresTestUtil.getPostgresConnection();
    if (!JdbcUtils.hasMinimumServerVersion(con, "12"))
    {
      System.out.println("Not running test for triggers on partitioned table because of outdated Postgres version");
      return;
    }

    TestUtil.executeScript(con, sql, true);
    TriggerReader reader = TriggerReaderFactory.createReader(con);

    List<TriggerDefinition> triggers = reader.getTriggerList(null, TEST_SCHEMA, null);
    assertEquals(1, triggers.size());
    assertEquals("some_trg", triggers.get(0).getObjectName());
  }
}
