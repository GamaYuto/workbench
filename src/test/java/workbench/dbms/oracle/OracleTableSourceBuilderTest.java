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
package workbench.dbms.oracle;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.OracleDbTest;
import workbench.resource.Settings;

import workbench.db.DbObjectFinder;
import workbench.db.JdbcUtils;
import workbench.db.TableDefinition;
import workbench.db.TableIdentifier;
import workbench.db.TableSourceBuilder;
import workbench.db.TableSourceBuilderFactory;
import workbench.db.WbConnection;

import workbench.sql.parser.ParserType;
import workbench.sql.parser.ScriptParser;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@OracleDbTest
public class OracleTableSourceBuilderTest
  extends WbTestCase
{

  public OracleTableSourceBuilderTest()
  {
    super("OracleTableSourceBuilderTest");
  }

  @BeforeEach
  public void setUp()
    throws Exception
  {
    OracleTestUtil.initTestCase();
  }

  @AfterEach
  public void cleanup()
    throws Exception
  {
    OracleTestUtil.cleanUpTestCase();
  }

  @Test
  public void testVectorColumn()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con, "Oracle not available");

    if (!JdbcUtils.hasMinimumServerVersion(con, "23"))
    {
      System.out.println("Oracle 23 not available, skipping test vor VECTOR data type");
      return;
    }

    String sql =
      """
      create table vector_test
      (
        id number,
        vector_binary vector(128, binary),
        vector_int8 vector(42, int8)
      )
      """;
    TestUtil.executeScript(con, sql);
    TableSourceBuilder builder = TableSourceBuilderFactory.getBuilder(con);
    TableDefinition tbl = con.getMetadata().getTableDefinition(new TableIdentifier("VECTOR_TEST"));
    String tableSource = builder.getTableSource(tbl.getTable(), tbl.getColumns());
//    System.out.println(tableSource);
    assertTrue(tableSource.contains("VECTOR(128,BINARY"));
    assertTrue(tableSource.contains("VECTOR(42,INT8"));
  }

  @Test
  public void testNestedTable()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con, "Oracle not available");

    OracleUtils.setFilterUniqueConstraintsForNestedTables(true);
    String sql =
      """
      create type list_t as table of varchar2(30);
      /
      create table nested_table
      (
        id number,
        list_data list_t
      )
      nested table list_data store as list_data_tab;
      """;

    TestUtil.executeScript(con, sql);
    TableSourceBuilder builder = TableSourceBuilderFactory.getBuilder(con);
    TableDefinition tbl = con.getMetadata().getTableDefinition(new TableIdentifier("NESTED_TABLE"));
    String tableSource = builder.getTableSource(tbl.getTable(), tbl.getColumns());
//    System.out.println(tableSource);
    assertTrue(tableSource.contains("NESTED TABLE LIST_DATA STORE AS LIST_DATA_TAB"));
  }

  @Test
  public void testIOT()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con, "Oracle not available");

    String sql =
      """
      create table iot1
      (
        id1 integer not null,
        id2 integer not null,
        some_column integer,
        constraint pk_iot1 primary key (id1, id2)
      )
      organization index
      compress 1
      overflow tablespace users""";

    TestUtil.executeScript(con, sql);
    TableSourceBuilder builder = TableSourceBuilderFactory.getBuilder(con);
    TableDefinition tbl = con.getMetadata().getTableDefinition(new TableIdentifier("IOT1"));
    String tableSource = builder.getTableSource(tbl.getTable(), tbl.getColumns());
//      System.out.println(tableSource);
    assertTrue(tableSource.contains("CONSTRAINT PK_IOT1 PRIMARY KEY (ID1, ID2)"));
    assertFalse(tableSource.contains("ALTER TABLE"));
    assertTrue(tableSource.contains("COMPRESS 1"));
    assertTrue(tableSource.contains("ORGANIZATION INDEX"));
    assertTrue(tableSource.contains("INCLUDING SOME_COLUMN"));
  }

  @Test
  public void testReadOnly()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con, "Oracle not available");

    String sql =
      """
      create table no_writes
      (
        id1 integer not null,
        id2 integer not null,
        some_column integer
      );
      alter table no_writes read only;""";

    TestUtil.executeScript(con, sql);
    TableSourceBuilder builder = TableSourceBuilderFactory.getBuilder(con);
    TableDefinition tbl = con.getMetadata().getTableDefinition(new TableIdentifier("NO_WRITES"));
    String tableSource = builder.getTableSource(tbl.getTable(), tbl.getColumns());
//    System.out.println(tableSource);
    assertTrue(tableSource.contains("READ ONLY"));
  }

  @Test
  public void testPartitions()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con, "Oracle not available");
    String sql =
      """
      create table part_test (
        part_key integer not null,
        some_data varchar(50)
      )
      enable row movement
      partition by list (part_key)
      (
        partition p_1 values (1),
        partition p_2 values (2)
      );
      """;

    TestUtil.executeScript(con, sql);

    TableSourceBuilder builder = TableSourceBuilderFactory.getBuilder(con);
    TableDefinition tbl = con.getMetadata().getTableDefinition(new TableIdentifier("PART_TEST"));
    String source = builder.getTableSource(tbl.getTable(), tbl.getColumns());
//      System.out.println(source);
    assertTrue(source.contains("PARTITION BY LIST (PART_KEY)"));
    assertTrue(source.contains("PARTITION P_1 VALUES (1)"));
    assertTrue(source.contains("PARTITION P_2 VALUES (2)"));
  }

  @Test
  public void testTemplateSubPartitions()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con, "Oracle not available");

    String sql =
      """
      create table subpart_test (
        part_key  integer not null,
        sub_key   integer not null,
        some_data varchar(50)
      )
      partition by list (part_key)
      subpartition by list (sub_key)
      subpartition template
      (
        subpartition sp_1 values (1,2,3),  subpartition sp_2 values (4,5,6))
      (
        partition p_1 values (1),
        partition p_2 values (2)
      );
      """;

    TestUtil.executeScript(con, sql);

    TableSourceBuilder builder = TableSourceBuilderFactory.getBuilder(con);
    TableDefinition tbl = con.getMetadata().getTableDefinition(new TableIdentifier("SUBPART_TEST"));
    String source = builder.getTableSource(tbl.getTable(), tbl.getColumns());
    String expected =
      """
      CREATE TABLE SUBPART_TEST
      (
         PART_KEY   NUMBER              NOT NULL,
         SUB_KEY    NUMBER              NOT NULL,
         SOME_DATA  VARCHAR2(50 Byte)
      )
      PARTITION BY LIST (PART_KEY)
      SUBPARTITION BY LIST (SUB_KEY)
      SUBPARTITION TEMPLATE
      (
        SUBPARTITION SP_1 VALUES (1, 2, 3),
        SUBPARTITION SP_2 VALUES (4, 5, 6)
      )
      (
        PARTITION P_1 VALUES (1)
        (
            SUBPARTITION P_1_SP_1 VALUES (1, 2, 3),
            SUBPARTITION P_1_SP_2 VALUES (4, 5, 6)
        ),
        PARTITION P_2 VALUES (2)
        (
            SUBPARTITION P_2_SP_1 VALUES (1, 2, 3),
            SUBPARTITION P_2_SP_2 VALUES (4, 5, 6)
        )
      )
      TABLESPACE USERS;""";
//      System.out.println(expected + "\n---\n" + source);
    assertEquals(expected, source.trim());
  }

  @Test
  public void testSubPartitions()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con, "Oracle not available");
    String sql =
      """
      create table subpart_test (
        part_key  integer not null,
        sub_key   integer not null,
        some_data varchar(50)
      )
      partition by list (part_key)
      subpartition by list (sub_key)
      (
        partition p_1 values (1) (subpartition p1_1 values (1) ),
        partition p_2 values (2) (subpartition p2_1 values (1) )
      );
      """;

    TestUtil.executeScript(con, sql);

    TableSourceBuilder builder = TableSourceBuilderFactory.getBuilder(con);
    TableDefinition tbl = con.getMetadata().getTableDefinition(new TableIdentifier("SUBPART_TEST"));
    String source = builder.getTableSource(tbl.getTable(), tbl.getColumns());
//      System.out.println(source);
    assertTrue(source.contains("PARTITION BY LIST (PART_KEY)"));
    assertTrue(source.contains("PARTITION P_1 VALUES (1)"));
    assertTrue(source.contains("PARTITION P_2 VALUES (2)"));
    assertTrue(source.contains("SUBPARTITION P1_1 VALUES (1)"));
    assertTrue(source.contains("SUBPARTITION P2_1 VALUES (1)"));
  }

  @Test
  public void testIdentity2()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con, "Oracle not available");

    if (!JdbcUtils.hasMinimumServerVersion(con, "12.1"))
    {
      System.out.println("No Oracle 12c available, skipping test");
      return;
    }
    String sql =
      """
      CREATE TABLE sample
      (
        id NUMBER GENERATED ALWAYS AS IDENTITY,
        sno GENERATED ALWAYS AS (CONCAT('SNO_#', to_char(id, 'FM000000'))) VIRTUAL
      );""";

    TestUtil.executeScript(con, sql);

    TableSourceBuilder builder = TableSourceBuilderFactory.getBuilder(con);
    TableDefinition def = con.getMetadata().getTableDefinition(new TableIdentifier("SAMPLE"));

    String source = builder.getTableSource(def.getTable(), def.getColumns());
    assertTrue(source.contains("ID   NUMBER              GENERATED ALWAYS AS IDENTITY NOT NULL"));
    assertTrue(source.contains("SNO  GENERATED ALWAYS AS ('SNO_#'||TO_CHAR(\"ID\",'FM000000'))"));
  }

  @Test
  public void test12c()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con, "Oracle not available");

    if (!JdbcUtils.hasMinimumServerVersion(con, "12.1"))
    {
      System.out.println("No Oracle 12c available, skipping test");
      return;
    }

    String sql =
      """
      create table default_null (id integer not null primary key, some_value varchar(100) default on null 'Arthur');
      create sequence test_sequence;
      create table sequence_default (id integer default test_sequence.nextval not null primary key);
      create table ident_default (id integer generated always as identity);
      create table ident_options (id integer generated always as identity start with 42 cache 50 maxvalue 42424242 cycle);
      """;
    TestUtil.executeScript(con, sql);

    TableSourceBuilder builder = TableSourceBuilderFactory.getBuilder(con);

    {
      TableDefinition defNull = con.getMetadata().getTableDefinition(new TableIdentifier("DEFAULT_NULL"));
      String source = builder.getTableSource(defNull.getTable(), defNull.getColumns());
      assertTrue(source.contains("DEFAULT ON NULL 'Arthur' NOT NULL"));
    }

    {
      TableDefinition seqDef = con.getMetadata().getTableDefinition(new TableIdentifier("SEQUENCE_DEFAULT"));
      String seqDefSql = builder.getTableSource(seqDef.getTable(), seqDef.getColumns());
      String owner = seqDef.getTable().getSchema();
      String expression = "DEFAULT \"" + owner + "\".\"TEST_SEQUENCE\".\"NEXTVAL\" NOT NULL";
      assertTrue(seqDefSql.contains(expression));
    }

    {
      TableDefinition ident1 = con.getMetadata().getTableDefinition(new TableIdentifier("IDENT_DEFAULT"));
      String identSql = builder.getTableSource(ident1.getTable(), ident1.getColumns());
      assertTrue(identSql.contains("ID  NUMBER   GENERATED ALWAYS AS IDENTITY NOT NULL"));
    }

    {
      TableDefinition ident1 = con.getMetadata().getTableDefinition(new TableIdentifier("IDENT_OPTIONS"));
      String identSql = builder.getTableSource(ident1.getTable(), ident1.getColumns());
      assertTrue(identSql.contains("ID  NUMBER   GENERATED ALWAYS AS IDENTITY START WITH 42 MAXVALUE 42424242 CYCLE CACHE 50 NOT NULL"));
    }
  }

  @Test
  public void testGetSource()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con, "Oracle not available");

    String ddl =
      """
      CREATE TABLE index_test (test_id integer not null, tenant_id integer);
      ALTER TABLE index_test
         ADD CONSTRAINT pk_indexes PRIMARY KEY (test_id)
         USING INDEX (CREATE INDEX idx_pk_index_test ON index_test (test_id, tenant_id) REVERSE);
      """;

    TestUtil.executeScript(con, ddl);

    TableIdentifier table = new DbObjectFinder(con).findTable(new TableIdentifier("INDEX_TEST"));
    assertNotNull(table);
    String sql = table.getSource(con).toString();

//    System.out.println(sql);
    //assertTrue(sql.indexOf("USING INDEX (") > 0);
    ScriptParser p = new ScriptParser(sql, ParserType.Oracle);
    assertEquals(2, p.getSize());
    String indexSql = p.getCommand(1);
    indexSql = indexSql.replaceAll("\\s+", " ");
//    System.out.println(indexSql);
    String expected = "ALTER TABLE INDEX_TEST ADD CONSTRAINT PK_INDEXES PRIMARY KEY (TEST_ID) USING INDEX ( CREATE INDEX IDX_PK_INDEX_TEST ON INDEX_TEST (TEST_ID ASC, TENANT_ID ASC) TABLESPACE USERS REVERSE )";
    assertEquals(expected, indexSql);
  }

  @Test
  public void testUniqueConstraintWithIndex()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con, "Oracle not available");

    String ddl =
      """
      CREATE TABLE uc_test (test_id integer not null, tenant_id integer);
      create unique index ux_test on uc_test(test_id);
      alter table uc_test add constraint unique_test_id unique (test_id) using index ux_test;
      """;
    TestUtil.executeScript(con, ddl);

    boolean showTablespace = Settings.getInstance().getBoolProperty("workbench.db.oracle.retrieve_tablespace", true);
    TableIdentifier table = new DbObjectFinder(con).findTable(new TableIdentifier("UC_TEST"));
    assertNotNull(table);
    try
    {
      Settings.getInstance().setProperty("workbench.db.oracle.retrieve_tablespace", false);
      String sql = table.getSource(con).toString();

//      System.out.println(sql);
      ScriptParser parser = new ScriptParser(sql, ParserType.Oracle);
      int size = parser.getSize();
      assertEquals(3, size);

      String createIdx =
        "CREATE UNIQUE INDEX UX_TEST\n" +
        "   ON UC_TEST (TEST_ID ASC)";
      assertEquals(createIdx, parser.getCommand(1).trim());

      String alter =
        "ALTER TABLE UC_TEST\n" +
        "   ADD CONSTRAINT UNIQUE_TEST_ID UNIQUE (TEST_ID)\n" +
        "   USING INDEX UX_TEST";
      assertEquals(alter, parser.getCommand(2).trim());
    }
    finally
    {
      Settings.getInstance().setProperty("workbench.db.oracle.retrieve_tablespace", showTablespace);
    }
  }

  @Test
  public void testJson()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con, "Oracle not available");

    String sql =
      """
      CREATE TABLE foo
      (
        ID INTEGER NOT NULL,
        DATA CLOB check (data is json)
      )
      """;
    TestUtil.executeScript(con, sql);
    TableIdentifier foo = new DbObjectFinder(con).findTable(new TableIdentifier("FOO"));
    String source = foo.getSource(con).toString().trim();
    assertTrue(source.contains("CHECK (data is json)"));

  }

  @Test
  public void testLobOptions()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con, "Oracle not available");

    String sql =
      """
      CREATE TABLE foo
      (
        ID   INTEGER NOT NULL,
        B1   BLOB,
        B2   BLOB,
        B3   BLOB,
        B4   BLOB,
        B5   CLOB,
        X1   XMLTYPE,
        X2   XMLTYPE
      )
      LOB (B1) STORE AS SECUREFILE (DISABLE STORAGE IN ROW RETENTION NONE COMPRESS MEDIUM NOCACHE )
      LOB (B2) STORE AS SECUREFILE (ENABLE STORAGE IN ROW RETENTION AUTO COMPRESS HIGH CACHE READS )
      LOB (B3) STORE AS SECUREFILE (ENABLE STORAGE IN ROW RETENTION MIN 1000 NOCOMPRESS CACHE )
      LOB (B4) STORE AS BASICFILE (ENABLE STORAGE IN ROW NOCACHE)
      LOB (B5) STORE AS SECUREFILE (ENABLE STORAGE IN ROW CACHE DEDUPLICATE)
      xmltype x1 STORE AS BASICFILE CLOB xmltype x2 STORE AS SECUREFILE BINARY XML;
      """;

    TestUtil.executeScript(con, sql);
    TableIdentifier foo = new DbObjectFinder(con).findTable(new TableIdentifier("FOO"));
    String source = foo.getSource(con).toString().trim();
//    System.out.println(source);
    assertTrue(source.contains("LOB (B1) STORE AS SECUREFILE (DISABLE STORAGE IN ROW RETENTION NONE COMPRESS MEDIUM NOCACHE)"));
    assertTrue(source.contains("LOB (B2) STORE AS SECUREFILE (ENABLE STORAGE IN ROW RETENTION AUTO COMPRESS HIGH CACHE READS)"));
    assertTrue(source.contains("LOB (B3) STORE AS SECUREFILE (ENABLE STORAGE IN ROW RETENTION MIN 1000 NOCOMPRESS CACHE)"));
    assertTrue(source.contains("LOB (B4) STORE AS BASICFILE (ENABLE STORAGE IN ROW NOCACHE)"));
    assertTrue(source.contains("LOB (B5) STORE AS SECUREFILE (ENABLE STORAGE IN ROW RETENTION AUTO NOCOMPRESS DEDUPLICATE CACHE)"));
    assertTrue(source.contains("XMLTYPE X1 STORE AS BASICFILE CLOB (ENABLE STORAGE IN ROW NOCACHE)"));
    assertTrue(source.contains("XMLTYPE X2 STORE AS SECUREFILE BINARY XML (ENABLE STORAGE IN ROW RETENTION AUTO NOCOMPRESS CACHE)"));
  }

}
