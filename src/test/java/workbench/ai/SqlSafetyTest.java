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
package workbench.ai;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class SqlSafetyTest
{
  @Test
  public void testPlainQueriesAreSafe()
  {
    assertFalse(SqlSafety.changesData("SELECT * FROM cliente"));
    assertFalse(SqlSafety.changesData("select id, nombre from cliente where ciudad = 'Cali';"));
    assertFalse(SqlSafety.changesData("WITH t AS (SELECT 1 AS x) SELECT * FROM t"));
    assertFalse(SqlSafety.changesData("(SELECT id FROM a) UNION (SELECT id FROM b)"));
    assertFalse(SqlSafety.changesData("EXPLAIN SELECT * FROM cliente"));
    assertFalse(SqlSafety.changesData("VALUES (1, 2)"));
    assertFalse(SqlSafety.changesData("-- only a comment"));
    assertFalse(SqlSafety.changesData(""));
    assertFalse(SqlSafety.changesData(null));
  }

  @Test
  public void testStatementsThatChangeSomething()
  {
    assertTrue(SqlSafety.changesData("UPDATE cliente SET ciudad = 'Cali'"));
    assertTrue(SqlSafety.changesData("delete from cliente"));
    assertTrue(SqlSafety.changesData("INSERT INTO cliente (id) VALUES (1)"));
    assertTrue(SqlSafety.changesData("DROP TABLE cliente"));
    assertTrue(SqlSafety.changesData("TRUNCATE TABLE cliente"));
    assertTrue(SqlSafety.changesData("ALTER TABLE cliente ADD x int"));
    assertTrue(SqlSafety.changesData("CREATE TABLE t (id int)"));
    assertTrue(SqlSafety.changesData("MERGE INTO a USING b ON (a.id = b.id) WHEN MATCHED THEN DELETE"));
    assertTrue(SqlSafety.changesData("GRANT SELECT ON cliente TO bob"));
    assertTrue(SqlSafety.changesData("CALL do_something()"));
  }

  @Test
  public void testHiddenWritingStatements()
  {
    assertTrue(SqlSafety.changesData("WITH old AS (SELECT id FROM cliente) DELETE FROM pedido WHERE cliente_id IN (SELECT id FROM old)"));
    assertTrue(SqlSafety.changesData("EXPLAIN ANALYZE UPDATE cliente SET ciudad = 'x'"));
    assertTrue(SqlSafety.changesData("SELECT * INTO nueva FROM cliente"));
    assertTrue(SqlSafety.changesData("SELECT 1; DROP TABLE cliente;"));
    assertTrue(SqlSafety.changesData("-- harmless comment\nDELETE FROM cliente"));
  }

  @Test
  public void testWordsInTextsAndCommentsAreIgnored()
  {
    assertFalse(SqlSafety.changesData("SELECT 'DELETE FROM x' AS texto FROM cliente"));
    assertFalse(SqlSafety.changesData("SELECT \"update\" FROM cliente"));
    assertFalse(SqlSafety.changesData("SELECT id /* DROP TABLE x */ FROM cliente -- DELETE everything"));
    assertFalse(SqlSafety.changesData("SELECT 'it''s; DROP TABLE x' FROM cliente"));
    assertFalse(SqlSafety.changesData("SELECT update_date, delete_flag, replace(nombre, 'a', 'b') FROM cliente"));
    assertFalse(SqlSafety.changesData("WITH t AS (SELECT replace(nombre, 'a', 'b') AS n FROM cliente) SELECT n FROM t"));
  }

  @Test
  public void testHasStatement()
  {
    assertTrue(SqlSafety.hasStatement("SELECT 1"));
    assertTrue(SqlSafety.hasStatement("-- comment\nSELECT 1;"));
    assertFalse(SqlSafety.hasStatement("-- no hay una tabla para eso"));
    assertFalse(SqlSafety.hasStatement("/* nothing */\n-- here"));
    assertFalse(SqlSafety.hasStatement(" ; "));
    assertFalse(SqlSafety.hasStatement(null));
  }
}
