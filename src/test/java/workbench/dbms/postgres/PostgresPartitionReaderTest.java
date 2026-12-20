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

import workbench.db.DbObjectFinder;
import workbench.db.DropType;
import workbench.db.JdbcUtils;
import workbench.db.TableIdentifier;
import workbench.db.TableSourceBuilder;
import workbench.db.TableSourceBuilderFactory;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@PostgresDbTest
public class PostgresPartitionReaderTest
  extends WbTestCase
{
  private final static String TESTID = "part_test";

  public PostgresPartitionReaderTest()
  {
    super("PgPartitionTest");
  }

  @BeforeEach
  public void setUpClass()
    throws Exception
  {
    PostgresTestUtil.initTestCase(TESTID);
  }

  @AfterEach
  public void tearDownClass()
    throws Exception
  {
    PostgresTestUtil.cleanUpTestCase();
  }


  @Test
  public void testRangePartition()
    throws Exception
  {
    WbConnection conn = PostgresTestUtil.getPostgresConnection();
    if (!JdbcUtils.hasMinimumServerVersion(conn, "10")) return;

    String sql =
      """
      create table range_table
      (
        id integer not null,
        order_date date not null,
        amount integer not null
      )
      partition by range (order_date);

      create table range_table_p1
        partition of range_table
        for values from (minvalue) to ('2018-01-01');

      create table range_table_p2
        partition of range_table
        for values from ('2018-01-01') to ('2019-01-01');

      create table range_table_p3
        partition of range_table
        for values from ('2019-01-01') to ('2020-01-01');
      commit;
      """;

    TestUtil.executeScript(conn, sql);

    DbObjectFinder finder = new DbObjectFinder(conn);
    TableIdentifier rangeTable = finder.findTable(new TableIdentifier(TESTID + ".range_table"));

    PostgresPartitionReader reader = new PostgresPartitionReader(rangeTable, conn);
    reader.readPartitionInformation();
    assertEquals("PARTITION BY RANGE (order_date)", reader.getPartitionDefinition());
    assertEquals("RANGE", reader.getStrategy());
    List<PostgresPartition> partitions = reader.getTablePartitions();
    assertNotNull(partitions);
    assertEquals(3, partitions.size());
    assertEquals("range_table_p1", partitions.get(0).getObjectName());
    assertEquals("FOR VALUES FROM (MINVALUE) TO ('2018-01-01')", partitions.get(0).getDefinition());
    assertEquals("range_table_p2", partitions.get(1).getObjectName());
    assertEquals("FOR VALUES FROM ('2018-01-01') TO ('2019-01-01')", partitions.get(1).getDefinition());
    assertEquals("range_table_p3", partitions.get(2).getObjectName());
    assertEquals("FOR VALUES FROM ('2019-01-01') TO ('2020-01-01')", partitions.get(2).getDefinition());

    String ddl = reader.getCreatePartitions();
    assertTrue(ddl.contains("CREATE TABLE range_table_p1"));
    assertTrue(ddl.contains("CREATE TABLE range_table_p2"));
    assertTrue(ddl.contains("CREATE TABLE range_table_p3"));

    TableIdentifier p1 = finder.findTable(new TableIdentifier(TESTID + ".range_table_p3"));
    TableSourceBuilder builder = TableSourceBuilderFactory.getBuilder(conn);
    String partDDL = builder.getTableSource(p1, DropType.none, false);
    assertTrue(partDDL.contains("PARTITION OF range_table"));
    assertTrue(partDDL.contains("FOR VALUES FROM ('2019-01-01') TO ('2020-01-01')"));
  }

  @Test
  public void textMixedExpression()
    throws Exception
  {
    WbConnection conn = PostgresTestUtil.getPostgresConnection();
    if (!JdbcUtils.hasMinimumServerVersion(conn, "11")) return;

    String sql =
      "create table mixed_expression\n" +
      "(\n" +
      "  id integer not null,\n" +
      "  code integer not null,\n" +
      "  some_date date not null,\n" +
      "  c1 integer,\n" +
      "  data text not null\n" +
      ")\n" +
      "partition by range (lower(data), c1, (code * 2));";

    TestUtil.executeScript(conn, sql);

    TableIdentifier tbl = new DbObjectFinder(conn).findTable(new TableIdentifier(TESTID + ".mixed_expression"));

    PostgresPartitionReader reader = new PostgresPartitionReader(tbl, conn);
    reader.readPartitionInformation();
    assertEquals("RANGE", reader.getStrategy());
    assertEquals("PARTITION BY RANGE (lower(data), c1, code * 2)", reader.getPartitionDefinition());
  }

  @Test
  public void testListPartition()
    throws Exception
  {
    WbConnection conn = PostgresTestUtil.getPostgresConnection();
    if (!JdbcUtils.hasMinimumServerVersion(conn, "10")) return;

    String sql =
      "create table list_table\n" +
      "(\n" +
      "  id integer not null,\n" +
      "  code integer not null\n" +
      ")\n" +
      "partition by list (code);\n" +
      "\n" +
      "create table list_table_p1 \n" +
      "  partition of list_table\n" +
      "  for values in (1,2,3,4);\n" +
      "  \n" +
      "create table list_table_p2 \n" +
      "  partition of list_table\n" +
      "  for values in (5,6,7,8);\n" +
      "commit;";

    TestUtil.executeScript(conn, sql);

    TableIdentifier rangeTable = new DbObjectFinder(conn).findTable(new TableIdentifier(TESTID + ".list_table"));

    PostgresPartitionReader reader = new PostgresPartitionReader(rangeTable, conn);
    reader.readPartitionInformation();
    assertEquals("LIST", reader.getStrategy());
    assertEquals("PARTITION BY LIST (code)", reader.getPartitionDefinition());
    List<PostgresPartition> partitions = reader.getTablePartitions();
    assertNotNull(partitions);
    assertEquals(2, partitions.size());
    assertEquals("list_table_p1", partitions.get(0).getObjectName());
    assertEquals("FOR VALUES IN (1, 2, 3, 4)", partitions.get(0).getDefinition());
    assertEquals("list_table_p2", partitions.get(1).getObjectName());
    assertEquals("FOR VALUES IN (5, 6, 7, 8)", partitions.get(1).getDefinition());

    String ddl = reader.getCreatePartitions();
    assertTrue(ddl.contains("CREATE TABLE list_table_p1"));
    assertTrue(ddl.contains("CREATE TABLE list_table_p2"));

    String source = rangeTable.getSource(conn).toString();
    assertTrue(source.contains("PARTITION BY LIST (code)"));
    assertTrue(source.contains("CREATE TABLE list_table_p1\n" +
                               "  PARTITION OF list_table\n" +
                               "  FOR VALUES IN (1, 2, 3, 4)"));
    assertTrue(source.contains("CREATE TABLE list_table_p2\n" +
                               "  PARTITION OF list_table\n" +
                               "  FOR VALUES IN (5, 6, 7, 8)"));
  }

  @Test
  public void testSubPartition1()
    throws Exception
  {
    WbConnection conn = PostgresTestUtil.getPostgresConnection();
    if (!JdbcUtils.hasMinimumServerVersion(conn, "13")) return;
    assertNotNull(conn);
    String sql =
      """
      create table sub_expr_table
      (
        id integer not null,
        code integer not null,
        some_date date not null,
        c1 integer,
        data text not null
      )
      partition by list (code);

      create table sub_expr_table_p1
        partition of sub_expr_table
        for values in (1,2,3,4)
        partition by range (lower(data), c1, (code * 2));
      commit;
      """;

    TestUtil.executeScript(conn, sql);

    DbObjectFinder finder = new DbObjectFinder(conn);
    TableIdentifier subTable = finder.findTable(new TableIdentifier(TESTID + ".sub_expr_table"));

    PostgresPartitionReader reader = new PostgresPartitionReader(subTable, conn);
    reader.readPartitionInformation();
    assertEquals("LIST", reader.getStrategy());
    List<PostgresPartition> partitions = reader.getTablePartitions();
    assertNotNull(partitions);
    assertEquals(1, partitions.size());
    assertEquals("RANGE", partitions.get(0).getSubPartitionStrategy());
    assertEquals("(lower(data), c1, code * 2)", partitions.get(0).getSubPartitionDefinition());

    TableIdentifier part1 = finder.findTable(new TableIdentifier(TESTID + ".sub_expr_table_p1"));
    PostgresPartition partition1 = PostgresPartitionReader.getPartitionDefinition(part1, conn);
    assertNotNull(partition1);
    assertEquals("FOR VALUES IN (1, 2, 3, 4)", partition1.getDefinition());
    assertEquals("lower(data), c1, code * 2", partition1.getSubPartitionDefinition());
    assertEquals("RANGE", partition1.getSubPartitionStrategy());
  }

  @Test
  public void testSubPartition2()
    throws Exception
  {
    WbConnection conn = PostgresTestUtil.getPostgresConnection();
    if (!JdbcUtils.hasMinimumServerVersion(conn, "10")) return;
    assertNotNull(conn);

    String sql =
      "create table sub_list_table\n" +
      "(\n" +
      "  id integer not null,\n" +
      "  code integer not null,\n" +
      "  some_date date not null \n" +
      ")\n" +
      "partition by list (code);\n" +

      "create table sub_list_table_p1 \n" +
      "  partition of sub_list_table \n" +
      "  for values in (1,2,3,4)" +
      "  partition by range (some_date);\n" +

      "create table sub_list_table_p1_p1 \n" +
      "  partition of sub_list_table_p1 \n" +
      "  for values from (minvalue) to ('2019-01-01');\n" +

      "create table sub_list_table_p1_p2 \n" +
      "  partition of sub_list_table_p1 \n" +
      "  for values from ('2019-01-01') to ('2020-01-01'); \n" +

      "create table sub_list_table_p2 \n" +
      "  partition of sub_list_table \n" +
      "  for values in (5,6,7,8)" +
      "  partition by range (some_date);\n" +

      "create table sub_list_table_p2_p1 \n" +
      "  partition of sub_list_table_p2 \n" +
      "  for values from (minvalue) to ('2019-01-01'); \n" +

      "create table sub_list_table_p2_p2 \n" +
      "  partition of sub_list_table_p2 \n" +
      "  for values from ('2019-01-01') to ('2020-01-01'); \n" +

      "commit;";

    TestUtil.executeScript(conn, sql);

    TableIdentifier subTable = new DbObjectFinder(conn).findTable(new TableIdentifier(TESTID + ".sub_list_table"));

    PostgresPartitionReader reader = new PostgresPartitionReader(subTable, conn);
    reader.readPartitionInformation();
    assertEquals("LIST", reader.getStrategy());

    assertEquals("PARTITION BY LIST (code)", reader.getPartitionDefinition());
    List<PostgresPartition> partitions = reader.getTablePartitions();

    assertNotNull(partitions);
    assertEquals(6, partitions.size());
    String subPart = partitions.get(0).getSubPartitionDefinition();
    assertEquals("RANGE", partitions.get(0).getSubPartitionStrategy());
    assertEquals("(some_date)", subPart);

    String source = subTable.getSource(conn).toString();
    assertTrue(source.contains("CREATE TABLE sub_list_table_p1\n" +
                               "  PARTITION OF sub_list_table\n" +
                               "  FOR VALUES IN (1, 2, 3, 4)\n" +
                               "  PARTITION BY RANGE (some_date);"));
    assertTrue(source.contains("CREATE TABLE sub_list_table_p2\n" +
                               "  PARTITION OF sub_list_table\n" +
                               "  FOR VALUES IN (5, 6, 7, 8)\n" +
                               "  PARTITION BY RANGE (some_date);"));
  }


  @Test
  public void testHashPartition()
    throws Exception
  {
    WbConnection conn = PostgresTestUtil.getPostgresConnection();
    if (!JdbcUtils.hasMinimumServerVersion(conn, "11")) return;

    String sql =
      "create table hash_table\n" +
      "(\n" +
      "  id integer not null,\n" +
      "  code integer not null\n" +
      ")\n" +
      "partition by hash (code);\n" +
      "\n" +
      "create table hash_table_p01 \n" +
      "  partition of hash_table\n" +
      "  for values with (modulus 2, remainder 0);\n" +
      "\n" +
      "create table hash_table_p02\n" +
      "  partition of hash_table\n" +
      "  for values with (modulus 2, remainder 1);\n" +
      "commit;";

    TestUtil.executeScript(conn, sql);

    TableIdentifier rangeTable = new DbObjectFinder(conn).findTable(new TableIdentifier(TESTID + ".hash_table"));

    PostgresPartitionReader reader = new PostgresPartitionReader(rangeTable, conn);
    reader.readPartitionInformation();
    assertEquals("HASH", reader.getStrategy());
    assertEquals("PARTITION BY HASH (code)", reader.getPartitionDefinition());
    List<PostgresPartition> partitions = reader.getTablePartitions();
    assertNotNull(partitions);
    assertEquals(2, partitions.size());
    assertEquals("hash_table_p01", partitions.get(0).getObjectName());
    assertEquals("FOR VALUES WITH (modulus 2, remainder 0)", partitions.get(0).getDefinition());
    assertEquals("hash_table_p02", partitions.get(1).getObjectName());
    assertEquals("FOR VALUES WITH (modulus 2, remainder 1)", partitions.get(1).getDefinition());

    String ddl = reader.getCreatePartitions();
    assertTrue(ddl.contains("CREATE TABLE hash_table_p01"));
    assertTrue(ddl.contains("CREATE TABLE hash_table_p02"));
  }

}
