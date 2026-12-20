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
import workbench.sql.lexer.SQLToken;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 *
 * @author Alfred Porter
 */
public class DynamicDelimiterTesterTest
  extends WbTestCase
{

  public DynamicDelimiterTesterTest()
  {
    super("DynamicDelimiterTesterTest");
  }

  @Test
  public void testWithAlternateDelimiter()
  {
    ScriptParser parser = new ScriptParser(ParserType.Oracle);
    parser.setDynamicDelimiterEnabled(false);
    parser.setAlternateDelimiter(DelimiterDefinition.DEFAULT_ORA_DELIMITER);
    String sql =
      """
      CREATE PROCEDURE foo(OUT p1 INT)
      BEGIN
         SELECT COUNT(*) INTO p1 FROM t;
      END
      /
      create table x (id int)
      /""";
    parser.setScript(sql);
    assertEquals(2, parser.getSize());
    assertTrue(parser.getCommand(0).startsWith("CREATE PROCEDURE"));
    assertTrue(parser.getCommand(1).startsWith("create table x"));
  }

  @Test
  public void testWithAlternateDelimiter2()
  {
    ScriptParser parser = new ScriptParser(ParserType.Standard);
    parser.setDynamicDelimiterEnabled(true);
    parser.setAlternateDelimiter(DelimiterDefinition.DEFAULT_ORA_DELIMITER);
    String sql =
      """
      WbDelimiter $$
      CREATE PROCEDURE foo(OUT p1 INT)
      BEGIN
         SELECT COUNT(*) INTO p1 FROM t;
      END
      $$
      WbDelimiter ;
      create table x (id int);
      """;
    parser.setScript(sql);
    assertEquals(4, parser.getSize());
    assertTrue(parser.getCommand(1).startsWith("CREATE PROCEDURE"));
    assertTrue(parser.getCommand(3).startsWith("create table"));
  }

  @Test
  public void testOnlyReservedWordAtStartOfStatement()
  {
    DynamicDelimiterTester tester = new DynamicDelimiterTester();
    SQLToken token = new SQLToken(SQLToken.RESERVED_WORD, "DELIMITER", 0, 0);
    assertTrue(tester.isDelimiterCommand(token, true));
    assertFalse(tester.isDelimiterCommand(token, false));

    token = new SQLToken(SQLToken.IDENTIFIER, "DELIMITER", 0, 0);
    assertFalse(tester.isDelimiterCommand(token, true));
    token = new SQLToken(SQLToken.LITERAL_STRING, "DELIMITER", 0, 0);
    assertFalse(tester.isDelimiterCommand(token, true));
  }

  @Test
  public void testDelimiterUpdates()
  {
    final String testDelimiter = "$$";

    DynamicDelimiterTester tester = new DynamicDelimiterTester();
    assertEquals(DelimiterDefinition.STANDARD_DELIMITER, tester.getCurrentDelimiter());

    SQLToken token = new SQLToken(SQLToken.RESERVED_WORD, "DELIMITER", 0, 0);
    tester.currentToken(token, true);
    assertEquals(DelimiterDefinition.STANDARD_DELIMITER, tester.getCurrentDelimiter());
    token = new SQLToken(SQLToken.IDENTIFIER, testDelimiter, 0, 0);
    tester.currentToken(token, false);
    assertEquals(testDelimiter, tester.getCurrentDelimiter().toString());
    tester.lineEnd();
    tester.statementFinished();

    token = new SQLToken(SQLToken.RESERVED_WORD, "DELIMITER", 0, 0);
    tester.currentToken(token, true);
    token = new SQLToken(SQLToken.IDENTIFIER, ";", 0, 0);
    tester.currentToken(token, false);
    assertEquals(";", tester.getCurrentDelimiter().toString());
    tester.lineEnd();
    tester.statementFinished();
  }

  @Test
  public void testStatementParsing()
  {
    String sql =
      """
      DELIMITER $$
      CREATE PROCEDURE sp_proc() BEGIN
        SELECT 1;
      END
      $$
      DELIMITER ;
      SELECT 1;
      """;
    ScriptParser parser = new ScriptParser();
    parser.setDynamicDelimiterEnabled(true);
    parser.setScript(sql);
    int count = parser.getStatementCount();
    assertEquals(4, count);
    assertTrue(parser.getCommand(0).startsWith("DELIMITER"));
    assertTrue(parser.getCommand(1).startsWith("CREATE"));
    assertTrue(parser.getCommand(2).startsWith("DELIMITER"));
    assertTrue(parser.getCommand(3).startsWith("SELECT"));
  }
}
