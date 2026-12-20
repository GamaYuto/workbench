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
package workbench.sql.wbcommands;

import java.sql.Statement;
import java.util.List;
import java.util.Set;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.resource.Settings;

import workbench.db.ConnectionMgr;
import workbench.db.DbObject;
import workbench.db.JdbcUtils;
import workbench.db.WbConnection;

import workbench.util.CollectionUtil;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class SourceTableArgumentTest
  extends WbTestCase
{

  public SourceTableArgumentTest()
  {
    super("SourceTableArgumentTest");
  }

  @Test
  public void testViews()
    throws Exception
  {
    WbConnection con = null;
    Statement stmt = null;
    try
    {
      TestUtil util = new TestUtil("includeview");
      con = util.getConnection();

      Settings.getInstance().setProperty("workbench.sql.ignorecatalog.h2", "includeview");
      con.getMetadata().clearIgnoredCatalogs();

      String script =
        """
        CREATE TABLE t1 (id integer);
        create view v1 as select * from t1;
        create view v2 as select * from t1;
        commit;
        """;
      TestUtil.executeScript(con, script);

      SourceTableArgument parser = new SourceTableArgument("v1", null, null, new String[] { "VIEW" }, con);
      List<DbObject> tables = parser.getObjects();
      assertEquals(1, tables.size());
      DbObject  tbl = tables.get(0);
      assertNotNull(tbl);
      assertEquals("V1", tbl.getObjectName());
      assertEquals("VIEW", tbl.getObjectType());

      parser = new SourceTableArgument("v%", null, null, new String[] { "VIEW" }, con);
      tables = parser.getObjects();
      assertEquals(2, tables.size());
      tbl = tables.get(0);
      assertNotNull(tbl);
      assertEquals("V1", tbl.getObjectName());
      assertEquals("VIEW", tbl.getObjectType());

      tbl = tables.get(1);
      assertNotNull(tbl);
      assertEquals("V2", tbl.getObjectName());
      assertEquals("VIEW", tbl.getObjectType());
    }
    finally
    {
      JdbcUtils.closeStatement(stmt);
      ConnectionMgr.getInstance().disconnectAll();
    }
  }

  @Test
  public void testExcludeWithWildcard()
    throws Exception
  {
    WbConnection con = null;
    Statement stmt = null;
    try
    {
      TestUtil util = new TestUtil("argsExclude");
      con = util.getConnection();

      Settings.getInstance().setProperty("workbench.sql.ignorecatalog.h2", "argsexclude");
      con.getMetadata().clearIgnoredCatalogs();

      String script =
        """
        CREATE TABLE t1 (id integer);
        create table t2 (id integer);
        create table t3 (id integer);
        create table ta (id integer);
        create table taa (id integer);
        create table taaa (id integer);
        create table tb (id integer);
        commit;
        """;
      TestUtil.executeScript(con, script);

      SourceTableArgument parser = new SourceTableArgument("t%", "ta%", null, new String[] { "TABLE" }, con);
      List<DbObject> tables = parser.getObjects();
      assertEquals(4, tables.size());
    }
    finally
    {
      JdbcUtils.closeStatement(stmt);
      ConnectionMgr.getInstance().disconnectAll();
    }
  }

  @Test
  public void testExcludeSingleTable()
    throws Exception
  {
    WbConnection con = null;
    Statement stmt = null;
    String oldCatIgnore = Settings.getInstance().getProperty("workbench.sql.ignorecatalog.h2", null);
    try
    {
      TestUtil util = new TestUtil("argsExclude");
      con = util.getConnection();
      con.getMetadata().clearIgnoredCatalogs();

      Settings.getInstance().setProperty("workbench.sql.ignorecatalog.h2", "argsExclude");

      String script =
        """
        CREATE SCHEMA one;
        SET SCHEMA one;
        CREATE TABLE t1 (id integer);
        create table t2 (id integer);
        create table t3 (id integer);
        create table ta (id integer);
        create table taa (id integer);
        create table taaa (id integer);
        create table tb (id integer);
        commit;
        """;
      TestUtil.executeScript(con, script);

      SourceTableArgument parser = new SourceTableArgument("t%", "T2,T3", null, new String[] { "TABLE" }, con);
      List<DbObject> tables = parser.getObjects();
      assertEquals(5, tables.size());
      for (DbObject tbl : tables)
      {
        if (tbl.getObjectName().equals("T2"))
        {
          fail("T2 not excluded!");
        }
        if (tbl.getObjectName().equals("T3"))
        {
          fail("T2 not excluded!");
        }
      }
    }
    finally
    {
      JdbcUtils.closeStatement(stmt);
      ConnectionMgr.getInstance().disconnectAll();
      Settings.getInstance().setProperty("workbench.sql.ignorecatalog.h2", oldCatIgnore);
    }
  }

  @Test
  public void testGetTables()
    throws Exception
  {
    WbConnection con = null;
    Statement stmt = null;
    String oldCatIgnore = Settings.getInstance().getProperty("workbench.sql.ignorecatalog.hsqldb", null);
    String schemaIgnore = Settings.getInstance().getProperty("workbench.sql.ignoreschema.hsqldb", null);
    try
    {
      Settings.getInstance().setProperty("workbench.sql.ignorecatalog.hsqldb", "args");
      Settings.getInstance().setProperty("workbench.sql.ignoreschema.hsqldb", null);

      TestUtil util = new TestUtil("args");
      con = util.getHSQLConnection("tableargs");

      String script =
        """
        create table arg_test (nr integer, data varchar(100));
        create table first_table (id integer);
        create table second_table (id integer);
        create schema myschema;
        set schema myschema;
        create table third_table (id integer);
        set schema public;
        commit;
        """;

      TestUtil.executeScript(con, script);

      con.getMetadata().clearIgnoredCatalogs();
      con.getMetadata().clearIgnoredSchemas();

      SourceTableArgument parser = new SourceTableArgument(null, con);
      List<DbObject> tables = parser.getObjects();
      assertEquals(0, tables.size());

      parser = new SourceTableArgument(" ", con);
      tables = parser.getObjects();
      assertEquals(0, tables.size());

      parser = new SourceTableArgument("first_table, second_table, myschema.third_table", con);
      tables = parser.getObjects();
      assertEquals(3, tables.size());
      assertTrue(tables.get(0).getObjectName().equalsIgnoreCase("first_table"));
      assertTrue(tables.get(1).getObjectName().equalsIgnoreCase("second_table"));
      assertTrue(tables.get(2).getObjectName().equalsIgnoreCase("third_table"));
      assertTrue(tables.get(2).getSchema().equalsIgnoreCase("myschema"));

      parser = new SourceTableArgument("*.*", con);
      tables = parser.getObjects();
      Set<String> names = CollectionUtil.caseInsensitiveSet("THIRD_TABLE", "ARG_TEST", "FIRST_TABLE", "SECOND_TABLE");
      assertEquals(names.size(), tables.size());
      for (DbObject tbl : tables)
      {
        assertTrue(names.remove(tbl.getObjectName()));
      }
      assertEquals(0, names.size());

      parser = new SourceTableArgument(null, null, "%", con);
      tables = parser.getObjects();
      assertEquals(4, tables.size());
    }
    finally
    {
      Settings.getInstance().setProperty("workbench.sql.ignorecatalog.h2", oldCatIgnore);
      Settings.getInstance().setProperty("workbench.sql.ignoreschema.h2", schemaIgnore);
      JdbcUtils.closeStatement(stmt);
      ConnectionMgr.getInstance().disconnectAll();
    }
  }

  @Test
  public void testGetObjectNames()
    throws Exception
  {
    String s = "\"MIND\",\"test\"";
    SourceTableArgument parser = new SourceTableArgument(null, null);
    List<String> tables = parser.getObjectNames(s);
    assertEquals(2, tables.size());
    assertEquals("\"MIND\"", tables.get(0));
    assertEquals("\"test\"", tables.get(1));
  }
}
