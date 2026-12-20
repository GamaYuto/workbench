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
package workbench.db;

import java.sql.Types;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import workbench.TestUtil;
import workbench.WbTestCase;

import workbench.sql.parser.ScriptParser;

import workbench.util.CollectionUtil;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class DbObjectChangerTest
  extends WbTestCase
{

  public DbObjectChangerTest()
  {
    super("DbObjectChangerTest");
  }

  @Test
  public void testGetDropPK_H2()
    throws Exception
  {
    try
    {
      TestUtil util = getTestUtil();
      WbConnection con = util.getConnection();
      String sql = "create table person (nr integer primary key, firstname varchar(100));\n" +
        "commit;\n";
      TestUtil.executeScript(con, sql);
      TableIdentifier table = new TableIdentifier("PERSON");
      table.setType("TABLE");
      DbObjectChanger changer = new DbObjectChanger(con);
      String drop = changer.getDropPK(table);
      TestUtil.executeScript(con, drop);
      TableDefinition tbl = con.getMetadata().getTableDefinition(table);
      assertNull(tbl.getTable().getPrimaryKeyName());
    }
    finally
    {
      ConnectionMgr.getInstance().disconnectAll();
    }
  }

  @Test
  public void testPostgreSQL()
    throws Exception
  {
    DbSettings settings = new DbSettings("postgresql");
    DbObjectChanger changer = new DbObjectChanger(settings);
    TableIdentifier table = new TableIdentifier("person_address");

    ColumnIdentifier pid = new ColumnIdentifier("person_id", Types.INTEGER);
    ColumnIdentifier aid = new ColumnIdentifier("address_id", Types.INTEGER);

    List<ColumnIdentifier> cols = CollectionUtil.arrayList(pid, aid);

    String sql = changer.getAddPK(table, cols);
    assertNotNull(sql);
    assertTrue(sql.contains("PRIMARY KEY (person_id, address_id)"));

    PkDefinition pk = new PkDefinition("pk_person_address", CollectionUtil.arrayList(new IndexColumn("person_id", 1)));
    table.setPrimaryKey(pk);
    sql = changer.getDropPK(table);
//    System.out.println(sql);
    assertEquals("ALTER TABLE person_address DROP CONSTRAINT pk_person_address CASCADE", sql);

    TableIdentifier renamedTable = new TableIdentifier("pers_addr");
    sql = changer.getRename(table, renamedTable);
    assertEquals("ALTER TABLE person_address RENAME TO pers_addr", sql);

    TableIdentifier newTable = table.createCopy();
    newTable.setComment("new comment");
    sql = changer.getCommentSql(table, newTable);
    assertEquals("COMMENT ON TABLE person_address IS 'new comment'", sql);

    Map<DbObject, DbObject> changed = new HashMap<>();
    newTable = new TableIdentifier("pers_addr");
    newTable.setComment("new comment");
    changed.put(table, newTable);
    sql = changer.getAlterScript(changed);
    System.out.println(sql);
    ScriptParser p = new ScriptParser(sql);
    assertEquals(2, p.getSize());
    assertEquals("COMMENT ON TABLE person_address IS 'new comment'", p.getCommand(0));
    assertEquals("ALTER TABLE person_address RENAME TO pers_addr", p.getCommand(1));

    table = new TableIdentifier("public", "bar");
    newTable = new TableIdentifier("foo", "bar");
    sql = changer.getSchemaChange(table, newTable);
    assertNotNull(sql);
    assertEquals("ALTER TABLE public.bar SET SCHEMA foo", sql);

    changed.clear();
    changed.put(table, newTable);
    sql = changer.getAlterScript(changed);
    p = new ScriptParser(sql);
    assertEquals(1, p.getSize());
    assertEquals("ALTER TABLE public.bar SET SCHEMA foo", p.getCommand(0));
  }

  @Test
  public void testRenameIndexPG()
    throws Exception
  {
    DbSettings settings = new DbSettings("postgresql");
    TableIdentifier tbl = new TableIdentifier("foo");
    DbObjectChanger changer = new DbObjectChanger(settings);
    IndexDefinition indexOld = new IndexDefinition(tbl, "foo_pkey");
    indexOld.setSchema("public");
    IndexDefinition indexNew = new IndexDefinition(tbl, "pk_foo");
    indexOld.setSchema("public");

    String ddl = changer.getRename(indexOld, indexNew);
    assertEquals("ALTER INDEX public.foo_pkey RENAME TO pk_foo", ddl);
  }

  @Test
  public void testSQLServer()
    throws Exception
  {
    DbSettings settings = new DbSettings("microsoft_sql_server");
    DbObjectChanger changer = new DbObjectChanger(settings);

    TableIdentifier oldTable = new TableIdentifier("dbo", "bar");
    TableIdentifier newTable = new TableIdentifier("foo", "bar");
    String sql = changer.getSchemaChange(oldTable, newTable);
    assertNotNull(sql);
    assertEquals("ALTER SCHEMA foo TRANSFER dbo.bar", sql);
  }

  @Test
  public void testRenameIndexSQLServer()
    throws Exception
  {
    DbSettings settings = new DbSettings("microsoft_sql_server");
    DbObjectChanger changer = new DbObjectChanger(settings);

    TableIdentifier oldTable = new TableIdentifier("dbo", "basetable");
    IndexDefinition oldIdx = new IndexDefinition(oldTable, "idx_column_one");
    oldIdx.setSchema("dbo");

    IndexDefinition newIndex = new IndexDefinition(oldTable, "idx_column1");
    newIndex.setSchema("dbo");

    String sql = changer.getRename(oldIdx, newIndex);
    assertEquals("sp_rename 'dbo.basetable.idx_column_one', 'idx_column1', 'INDEX'", sql);
  }

  @Test
  public void testRenameIndexOracle()
    throws Exception
  {
    DbSettings settings = new DbSettings("oracle");
    DbObjectChanger changer = new DbObjectChanger(settings);

    TableIdentifier oldTable = new TableIdentifier("hr", "basetable");
    IndexDefinition oldIdx = new IndexDefinition(oldTable, "idx_column_one");
    oldIdx.setSchema("hr");

    IndexDefinition newIndex = new IndexDefinition(oldTable, "idx_column1");
    newIndex.setSchema("hr");

    String sql = changer.getRename(oldIdx, newIndex);
    assertEquals("ALTER INDEX hr.idx_column_one RENAME TO idx_column1", sql);
  }

  @Test
  public void testRenameIndexMySQL()
    throws Exception
  {
    DbSettings settings = new DbSettings("mysql");
    DbObjectChanger changer = new DbObjectChanger(settings);

    TableIdentifier oldTable = new TableIdentifier("data", null, "basetable");
    IndexDefinition oldIdx = new IndexDefinition(oldTable, "idx_column_one");
    oldIdx.setSchema("data");

    IndexDefinition newIndex = new IndexDefinition(oldTable, "idx_column1");
    newIndex.setSchema("data");

    String sql = changer.getRename(oldIdx, newIndex);
    assertEquals("ALTER TABLE data.basetable RENAME INDEX idx_column_one TO idx_column1", sql);
  }

  @Test
  public void testMySQL()
    throws Exception
  {
    DbSettings settings = new DbSettings("mysql");
    DbObjectChanger changer = new DbObjectChanger(settings);

    TableIdentifier oldTable = new TableIdentifier("first_db", null, "bar");
    TableIdentifier newTable = new TableIdentifier("second_db", null, "bar");
    String sql = changer.getCatalogChange(oldTable, newTable);
    assertEquals("RENAME TABLE first_db.bar TO second_db.bar", sql);
  }

}
