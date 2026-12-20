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
package workbench.gui.completion;

import workbench.WbTestCase;

import workbench.db.TableIdentifier;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class DeleteAnalyzerTest
  extends WbTestCase
{
  public DeleteAnalyzerTest()
  {
    super("DeleteAnalyzer");
  }

  @Test
  public void testGetTable()
  {
    String sql = "DELETE FROM public.sometable WHERE foo = 1";
    DeleteAnalyzer analyzer = new DeleteAnalyzer(null, sql, sql.indexOf("foo") - 1);
    analyzer.checkContext();
    TableIdentifier table = analyzer.getTableForColumnList();
    assertNotNull(table);
    assertEquals("public", table.getSchema());
    assertEquals("sometable", table.getTableName());
  }

  @Test
  public void testAlternateSeparator()
  {
    String sql = "DELETE FROM mylib/sometable WHERE foo = 1";
    DeleteAnalyzer analyzer = new DeleteAnalyzer(null, sql, sql.indexOf("foo") - 1);
    analyzer.setCatalogSeparator('/');
    analyzer.checkContext();
    TableIdentifier table = analyzer.getTableForColumnList();
    assertNotNull(table);
    assertEquals("mylib", table.getCatalog());
    assertEquals("sometable", table.getTableName());
  }
}
