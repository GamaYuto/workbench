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

import java.sql.SQLException;
import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.PostgresDbTest;

import workbench.db.DbMetadata;
import workbench.db.DbObjectFinder;
import workbench.db.IndexDefinition;
import workbench.db.IndexReader;
import workbench.db.JdbcUtils;
import workbench.db.PkDefinition;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import workbench.sql.parser.ParserType;
import workbench.sql.parser.ScriptParser;

import workbench.util.SqlUtil;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;;

@PostgresDbTest
public class PostgresIndexReaderTest
  extends WbTestCase
{
  private static final String TESTID = "indexreader";

  public PostgresIndexReaderTest()
  {
    super("PostgresIndexReaderTest");
  }

  @BeforeEach
  public void setup()
    throws Exception
  {
    PostgresTestUtil.initTestCase(TESTID);
  }

  @AfterEach
  public void cleanup()
    throws Exception
  {
    PostgresTestUtil.cleanUpTestCase();
  }

  @Test
  public void testGetOverlapsPK()
    throws Exception
  {
    WbConnection conn = PostgresTestUtil.getPostgresConnection();
    Assumptions.assumeTrue(JdbcUtils.hasMinimumServerVersion(conn, "18.0"));

    String checkExtension =
      """
      select exists (select * from pg_extension where extname = 'btree_gist')
      """;

    boolean exists = TestUtil.getBooleanValue(conn, checkExtension);
    Assumptions.assumeTrue(exists, "No btree-gist extension available. Skipping test for WITHOUT OVERLAPS");

    String sql =
      """
      CREATE TABLE employee
      (
        id bigint,
        name varchar(200),
        department varchar(50),
        salary decimal(10,2) not null,
        valid_period tsrange not null,

        primary key (id, valid_period without overlaps)
      );
      """;

    TestUtil.executeScript(conn, sql);
    TableIdentifier table = new DbObjectFinder(conn).findTable(new TableIdentifier("employee"));
    IndexReader reader = conn.getMetadata().getIndexReader();
    PkDefinition pk = reader.getPrimaryKey(table);
    assertNotNull(pk.getNativePkSource());
    assertTrue(pk.getNativePkSource().contains("WITHOUT OVERLAPS"));
    assertEquals(2, pk.getColumns().size());
  }

  @Test
  public void testGetIndexList()
    throws Exception
  {
    WbConnection conn = PostgresTestUtil.getPostgresConnection();
    assertNotNull(conn);

    String sql =
      """
      CREATE TABLE foo
      (
         id integer not null primary key,
         code varchar(40) not null,
         name text not null,
         some_date date
      );

      CREATE unique INDEX foo_one ON foo (code);
      CREATE INDEX name_lower ON foo (lower((name)::text));

      COMMIT;
      """;

    TestUtil.executeScript(conn, sql);

    DbMetadata meta = conn.getMetadata();
    IndexReader reader = meta.getIndexReader();

    assertTrue(reader.supportsIndexList());
    List<IndexDefinition> indexList = reader.getIndexes(null, TESTID, null, null);
    assertNotNull(indexList);
    assertEquals(3, indexList.size());
  }

  @Test
  public void testGetIndexSource()
    throws SQLException
  {
    WbConnection conn = PostgresTestUtil.getPostgresConnection();
    assertNotNull(conn);

    DbMetadata meta = conn.getMetadata();
    IndexReader reader = meta.getIndexReader();

    assertNotNull(reader);
    assertTrue(reader instanceof PostgresIndexReader);

    TestUtil.executeScript(conn,
      """
      create table person (id integer, firstname varchar(50), lastname varchar(50));
      create index idx_person_id on person (id);
      create index idx_person_name_lower on person (id, (lower(lastname)));
      alter table person add constraint unique_firstname unique (firstname);
      commit;
      """);

    boolean hasIndexStats = JdbcUtils.hasMinimumServerVersion(conn, "11");
    if (hasIndexStats)
    {
      TestUtil.executeScript(conn,
        """
        alter index idx_person_name_lower alter column 2 set statistics 42;
        commit;
        """);
    }

    TableIdentifier table = new DbObjectFinder(meta).findTable(new TableIdentifier("person"));
    List<IndexDefinition> indexes = reader.getTableIndexList(table, true);

    assertFalse(indexes.isEmpty());

    IndexDefinition idIndex = IndexDefinition.findIndex(indexes, "idx_person_id", TESTID);
    assertNotNull(idIndex);
    String sql = idIndex.getSource(conn).toString();
    String type = SqlUtil.getCreateType(sql);

    assertEquals("INDEX", type);
    assertTrue(sql.contains("idx_person_id"));
    assertTrue(sql.contains("(id"));

    IndexDefinition lowerIndex = IndexDefinition.findIndex(indexes, "idx_person_name_lower", TESTID);
    assertNotNull(lowerIndex);
    sql = lowerIndex.getSource(conn).toString();
    assertTrue(sql.contains("lower((lastname)::text)"));
    if (hasIndexStats)
    {
      assertTrue(sql.contains("ALTER INDEX idx_person_name_lower ALTER COLUMN 2 SET STATISTICS 42"));
    }

    IndexDefinition uniqueIndex = IndexDefinition.findIndex(indexes, "unique_firstname", TESTID);
    assertNotNull(uniqueIndex);
    sql = uniqueIndex.getSource(conn).toString();
    assertTrue(sql.startsWith("ALTER TABLE"));
    assertTrue(sql.contains("UNIQUE"));
  }

  @Test
  public void testPartialIndex()
    throws SQLException
  {
    WbConnection conn = PostgresTestUtil.getPostgresConnection();
    assertNotNull(conn);

    DbMetadata meta = conn.getMetadata();
    IndexReader reader = meta.getIndexReader();

    assertNotNull(reader);
    assertTrue(reader instanceof PostgresIndexReader);

    TestUtil.executeScript(conn,
      """
      create table person (id integer, firstname varchar(50), lastname varchar(50), active boolean);
      create index idx_person_id on person (id) where active;
      commit;
      """);

    TableIdentifier table = new DbObjectFinder(meta).findTable(new TableIdentifier("person"));
    List<IndexDefinition> indexes = reader.getTableIndexList(table, true);

    assertEquals(1, indexes.size());

    IndexDefinition index = indexes.get(0);
    assertEquals("idx_person_id", index.getObjectName());
    assertEquals("active", index.getFilterExpression());
  }

  @Test
  public void testTableSourceWithIndexes()
    throws Exception
  {
    String sql =
      """
      CREATE TABLE films
      (
         code       char(5),
         title      varchar(40),
         did        integer,
         date_prod  date,
         kind       varchar(10),
         len        interval
      );

      ALTER TABLE films
         ADD CONSTRAINT production UNIQUE (date_prod);
      CREATE INDEX title_idx_nulls_low ON films USING btree (title NULLS FIRST);
      CREATE INDEX lower_title_idx ON films USING btree (lower((title)::text));
      COMMIT;
      """;

    WbConnection conn = PostgresTestUtil.getPostgresConnection();
    assertNotNull(conn);

    DbMetadata meta = conn.getMetadata();
    IndexReader reader = meta.getIndexReader();

    assertNotNull(reader);
    assertTrue(reader instanceof PostgresIndexReader);

    TestUtil.executeScript(conn, sql);

    boolean hasIndexStats = JdbcUtils.hasMinimumServerVersion(conn, "11");
    if (hasIndexStats)
    {
      TestUtil.executeScript(conn,
        """
        alter index lower_title_idx alter column 1 set statistics 42;
        commit;\n
        """);
    }

    TableIdentifier table = new DbObjectFinder(meta).findTable(new TableIdentifier("films"));
    List<IndexDefinition> indexes = reader.getTableIndexList(table, false);
    assertEquals(3, indexes.size());

    String source = table.getSource(conn).toString();
//    System.out.println("***** \n" + source);
    ScriptParser p = new ScriptParser(source, ParserType.Postgres);
    int numStatemts = hasIndexStats ? 5 : 4;
    assertEquals(numStatemts, p.getSize());
    String alter = p.getCommand(1);
    assertTrue(alter.startsWith("ALTER TABLE films"));

    // the order in which the statements are generated is not the same on all Postgres versions.
    // so I need to iterate over the
    for (int i=2; i < p.getSize(); i++)
    {
      String cmd = p.getCommand(i).trim();
      if (cmd.contains("title_idx_nulls_low"))
      {
        // Postgres 11 returns the index name with the schema prefix,
        // older versions did not do that. So I'm comparing start and end, rather than the complete statement
        assertTrue(cmd.startsWith("CREATE INDEX IF NOT EXISTS title_idx_nulls_low"));
        assertTrue(cmd.endsWith("USING btree (title NULLS FIRST)"));
      }
      else if (cmd.startsWith("CREATE INDEX") && cmd.contains("lower_title_idx"))
      {
        assertTrue(cmd.startsWith("CREATE INDEX IF NOT EXISTS lower_title_idx ON "));
        assertTrue(cmd.endsWith("USING btree (lower((title)::text))"));
      }
      else if (cmd.startsWith("ALTER INDEX"))
      {
        assertTrue(cmd.equals("ALTER INDEX lower_title_idx ALTER COLUMN 1 SET STATISTICS 42"));
      }
    }
  }

}
