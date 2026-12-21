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

import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;

import workbench.sql.annotations.ColumnFilterAnnotation;
import workbench.sql.annotations.ResultNameAnnotation;
import workbench.sql.annotations.WbAnnotation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class TableDataQueryTest
  extends WbTestCase
{
  public TableDataQueryTest()
  {
    super("TableDataQueryTest");
  }

  private List<ColumnIdentifier> columns()
  {
    return columns(false);
  }

  private List<ColumnIdentifier> columns(boolean upperCase)
  {
    List<ColumnIdentifier> cols = new ArrayList<>();
    ColumnIdentifier id = new ColumnIdentifier(upperCase ? "ID" : "id", Types.INTEGER);
    id.setDbmsType("INTEGER");
    ColumnIdentifier name = new ColumnIdentifier(upperCase ? "NAME" : "name", Types.VARCHAR);
    name.setDbmsType("VARCHAR(20)");
    ColumnIdentifier born = new ColumnIdentifier(upperCase ? "BORN" : "born", Types.DATE);
    born.setDbmsType("DATE");
    cols.add(id);
    cols.add(name);
    cols.add(born);
    return cols;
  }

  @Test
  public void testBuildSql()
  {
    // without a connection the columns cannot be resolved, so all columns are selected
    String sql = TableDataQuery.buildSql(null, new TableIdentifier("person"), new ArrayList<>(), 100, null);
    assertNotNull(sql);

    // the SQL tab adds the semicolon
    assertFalse(sql.trim().endsWith(";"));
    assertTrue(sql.startsWith("-- @" + ColumnFilterAnnotation.ANNOTATION + " person\n-- @" + ResultNameAnnotation.ANNOTATION + " person\n"), sql);
    assertTrue(sql.contains("SELECT *"), sql);
    assertTrue(sql.contains("FROM person"), sql);
  }

  @Test
  public void testAnnotationsAreFound()
  {
    String sql = TableDataQuery.buildSql(null, new TableIdentifier("person"), new ArrayList<>(), -1, null);

    List<WbAnnotation> annotations = WbAnnotation.readAllAnnotations(sql, new ColumnFilterAnnotation(), new ResultNameAnnotation());
    assertEquals(2, annotations.size());

    ColumnFilterAnnotation filter = WbAnnotation.findAnnotation(annotations, ColumnFilterAnnotation.class);
    assertNotNull(filter);
    // the table is needed to search in the database
    assertEquals("person", filter.getValue());

    ResultNameAnnotation name = WbAnnotation.findAnnotation(annotations, ResultNameAnnotation.class);
    assertNotNull(name);
    assertEquals("person", name.getValue());
  }

  @Test
  public void testLimitAndWhere()
    throws Exception
  {
    WbConnection con = getTestUtil().getConnection();
    TestUtil.executeScript(con, "create table person (id integer, name varchar(20), born date)");

    TableIdentifier tbl = new TableIdentifier("PERSON");

    String limited = TableDataQuery.buildSql(con, tbl, columns(true), 100, null);
    assertTrue(limited.contains("LIMIT 100"), limited);
    assertFalse(limited.toUpperCase().contains("WHERE"), limited);

    String all = TableDataQuery.buildSql(con, tbl, columns(true), 0, null);
    assertFalse(all.toUpperCase().contains("LIMIT"), all);

    String searched = TableDataQuery.buildSql(con, tbl, columns(true), 100, "UPPER(NAME) LIKE '%AR%'");
    int where = searched.indexOf("WHERE UPPER(NAME) LIKE '%AR%'");
    int limit = searched.indexOf("LIMIT 100");
    assertTrue(where > 0, searched);
    assertTrue(limit > where, searched);

    // the statement that was created must be valid and return the rows
    TestUtil.executeScript(con,
      "insert into person values (1, 'Maria', null);\n" +
      "insert into person values (2, 'Pedro', null);\n" +
      "insert into person values (3, 'Marcos', null);\n" +
      "commit;\n");
    try (Statement stmt = con.createStatement(); ResultSet rs = stmt.executeQuery(searched.substring(searched.indexOf("SELECT"))))
    {
      int rows = 0;
      while (rs.next()) rows++;
      assertEquals(2, rows);
    }
  }

  @Test
  public void testWhereForCharacterColumns()
  {
    List<String> names = List.of("name");
    assertEquals("UPPER(name) LIKE '%MAR%'", TableDataQuery.buildWhere(null, columns(), names, List.of("mar")));
    assertEquals("UPPER(name) LIKE '%O''HARA%'", TableDataQuery.buildWhere(null, columns(), names, List.of("O'Hara")));
    // the name of the column is not case sensitive
    assertEquals("UPPER(name) LIKE '%X%'", TableDataQuery.buildWhere(null, columns(), List.of("NAME"), List.of("x")));
  }

  @Test
  public void testWhereForNumericColumns()
  {
    List<String> names = List.of("id");
    assertEquals("id = 42", TableDataQuery.buildWhere(null, columns(), names, List.of("42")));
    assertEquals("id = 4.5", TableDataQuery.buildWhere(null, columns(), names, List.of("4,5")));
    assertEquals("id = 4.5", TableDataQuery.buildWhere(null, columns(), names, List.of("4.5")));
    // not a number: nothing to search for in the database
    assertNull(TableDataQuery.buildWhere(null, columns(), names, List.of("4a")));
    assertNull(TableDataQuery.buildWhere(null, columns(), names, List.of("1; drop table person")));
  }

  @Test
  public void testWhereIgnoresUnusableTexts()
  {
    List<String> names = List.of("id", "name", "born", "unknown");
    assertNull(TableDataQuery.buildWhere(null, columns(), names, List.of("", " ", "2020-01-01", "x")));
    assertEquals("id = 1 AND UPPER(name) LIKE '%A%'", TableDataQuery.buildWhere(null, columns(), names, List.of("1", "a", "2020", "x")));
  }
}
