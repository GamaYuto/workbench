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
package workbench.gui.actions.clipboard;

import workbench.WbTestCase;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class CreateSnippetActionTest
  extends WbTestCase
{

  public CreateSnippetActionTest()
  {
    super("SnippetTest");
  }

  @Test
  public void testMakeJavaTextBlock()
  {
    String input =
      "SELECT * \n" +
      "FROM some_table;";

    String code = CreateSnippetAction.makeJavaString(input, true, true);
    String expected =
      "String sql = \n" +
      "    \"\"\"\n" +
      "    SELECT * \n" +
      "    FROM some_table;\n" +
      "    \"\"\";";
//    System.out.println(code);
    assertEquals(expected, code.trim());
  }

  @Test
  public void testMakeJavaString()
  {
    String input =
      "SELECT * \n" +
      "FROM some_table;";

    String code = CreateSnippetAction.makeJavaString(input, true, false);
    assertFalse(code.contains("_table;"));

    code = CreateSnippetAction.makeJavaString(input, false, false);
    assertTrue(code.contains("_table;"));

    input =
      "CREATE OR REPLACE FUNCTION update_person2() \n" +
      "RETURNS trigger AS \n" +
      "$body$\n" +
      "BEGIN\n" +
      "   if new.comment IS NULL then\n" +
      "      new.comment = 'n/a';\n" +
      "   end if;\n" +
      "   RETURN NEW;\n" +
      "END;\n" +
      "$body$ \n" +
      "LANGUAGE plpgsql;\n" +
      "/\n";

    code = CreateSnippetAction.makeJavaString(input, true, false);
    assertTrue(code.contains("\"   end if \\n\" +"));

    code = CreateSnippetAction.makeJavaString(input, false, false);
    assertTrue(code.contains("\"   end if; \\n\" +"));
  }
}
