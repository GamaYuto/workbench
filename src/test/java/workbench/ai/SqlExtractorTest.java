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

import workbench.WbTestCase;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class SqlExtractorTest
  extends WbTestCase
{
  public SqlExtractorTest()
  {
    super("SqlExtractorTest");
  }

  @Test
  public void testCodeBlock()
  {
    assertEquals("select 1;", SqlExtractor.extract("```sql\nselect 1;\n```"));
    assertEquals("select 2", SqlExtractor.extract("```\nselect 2\n```"));
    assertEquals("select 3", SqlExtractor.extract("```SQL\r\nselect 3\r\n```"));
  }

  @Test
  public void testTextAroundTheBlockIsRemoved()
  {
    String answer = "Here is the query:\n\n```sql\nselect id\nfrom cliente\nwhere ciudad = 'Cali';\n```\n\nThis returns all customers.";
    assertEquals("select id\nfrom cliente\nwhere ciudad = 'Cali';", SqlExtractor.extract(answer));
  }

  @Test
  public void testOnlyTheFirstBlockIsUsed()
  {
    String answer = "```sql\nselect 1;\n```\nand an alternative:\n```sql\nselect 2;\n```";
    assertEquals("select 1;", SqlExtractor.extract(answer));
  }

  @Test
  public void testAnswerThatWasCutOff()
  {
    assertEquals("select 4\nfrom cliente", SqlExtractor.extract("```sql\nselect 4\nfrom cliente"));
  }

  @Test
  public void testNoCodeBlock()
  {
    assertEquals("select 5;", SqlExtractor.extract("  select 5;  \n"));
    assertEquals("-- missing: the table is not in the schema", SqlExtractor.extract("-- missing: the table is not in the schema"));
  }

  @Test
  public void testEmptyAnswer()
  {
    assertEquals("", SqlExtractor.extract(null));
    assertEquals("", SqlExtractor.extract(""));
    assertEquals("", SqlExtractor.extract("  \n "));
  }

  @Test
  public void testIndentationInsideTheBlockIsKept()
  {
    String answer = "```sql\nselect a,\n       b\n  from t;\n```";
    assertEquals("select a,\n       b\n  from t;", SqlExtractor.extract(answer));
  }
}
