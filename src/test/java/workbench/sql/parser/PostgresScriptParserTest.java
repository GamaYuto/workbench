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
package workbench.sql.parser;

import workbench.WbTestCase;

import workbench.sql.DelimiterDefinition;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class PostgresScriptParserTest
  extends WbTestCase
{

  @Test
  @Disabled(value = "Not yet implemented")
  public void testDollarQuoting()
  {
    String sql = "select format($ddl$drop index %I;$ddl$, index_name) from pg_indexes";
    ScriptParser parser = new ScriptParser(ParserType.Postgres);
    parser.setScript(sql);
    int count = parser.getStatementCount();
    assertEquals(1, count);
    assertTrue(parser.getCommand(0).startsWith("select"));
  }

  @Test
  public void testNestedDollarQuoting()
  {
    String sql =
      """
      CREATE OR REPLACE FUNCTION outer()
        RETURNS void
      AS
      $outer$
      DECLARE
        s text
      BEGIN
        CREATE OR REPLACE FUNCTION inner()
          RETURNS text AS $inner$
        BEGIN
          RETURN 'inner'
        END
        $inner$ language plpgsql

        SELECT inner() INTO s
        RAISE NOTICE '%', s

        DROP FUNCTION inner()
      END
      $outer$
      language plpgsql;
      commit;
      """;

    ScriptParser parser = new ScriptParser(ParserType.Postgres);
    parser.setScript(sql);
    int count = parser.getStatementCount();
    assertEquals(2, count);
    assertTrue(parser.getCommand(0).startsWith("CREATE"));
    assertTrue(parser.getCommand(1).equals("commit"));
  }

  @Test
  public void testPgCopy()
  {
    String script =
      """
      truncate table foo;
      copy foo from stdin;
      1,foo
      2,bar
      \\.
      commit;""";
    ScriptParser parser = new ScriptParser(ParserType.Postgres);
    parser.setScript(script);
    int count = parser.getStatementCount();
    assertEquals(3, count);
//    System.out.println(parser.getCommand(1));
    assertEquals("truncate table foo", parser.getCommand(0));
    assertEquals("commit", parser.getCommand(2));
  }

  @Test
  public void testPgScript()
  {
    String script =
      """
      create table one (id integer)
      /?

      create table two (id integer)
      /?

      do $$
      declare
          selectrow record;
      begin
        for selectrow in
            select 'ALTER TABLE '|| t.table_name || ' ADD COLUMN foo integer NULL' as script
            from information_schema.tables t
            where t.table_schema = 'stuff'
        loop
          execute selectrow.script;
        end loop
      end;
      $$
      /?
      """;

    ScriptParser parser = new ScriptParser(script, ParserType.Postgres);
    parser.setAlternateDelimiter(new DelimiterDefinition("/?"));
    int count = parser.getStatementCount();
    assertEquals(3, count);
    assertEquals("create table one (id integer)", parser.getCommand(0));
    assertEquals("create table two (id integer)", parser.getCommand(1));
//    System.out.println(parser.getCommand(2));
    assertFalse(parser.getCommand(2).contains("/?"));
    assertTrue(parser.getCommand(2).trim().endsWith("$$"));

    script =
      """
      create table one (id integer)
      GO

      create table two (id integer)
      GO

      do $$
      declare
          selectrow record;
      begin
        for selectrow in
            select 'ALTER TABLE '|| t.table_name || ' ADD COLUMN foo integer NULL' as script
            from information_schema.tables t
            where t.table_schema = 'stuff'
        loop
          execute selectrow.script;
        end loop
      end;
      $$
      GO
      """;

    parser = new ScriptParser(script, ParserType.Postgres);
    parser.setAlternateDelimiter(DelimiterDefinition.DEFAULT_MS_DELIMITER);
    count = parser.getStatementCount();
    assertEquals(3, count);
    assertEquals("create table one (id integer)", parser.getCommand(0));
    assertEquals("create table two (id integer)", parser.getCommand(1));
    assertFalse(parser.getCommand(2).contains("GO"));
    assertTrue(parser.getCommand(2).trim().endsWith("$$"));
  }

}
