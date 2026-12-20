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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class LockStatementAnalyzerTest
{

  @Test
  public void testAnalyzer()
  {
    String sql = "lock  in exclusive mode;";
    LockStatementAnalyzer analyzer = new LockStatementAnalyzer(null, sql, 5);
    analyzer.checkContext();
    assertEquals(BaseAnalyzer.CONTEXT_TABLE_LIST, analyzer.getContext());

    analyzer = new LockStatementAnalyzer(null, sql, sql.indexOf("in") + 2);
    analyzer.checkContext();
    assertEquals(BaseAnalyzer.CONTEXT_KW_LIST, analyzer.getContext());
  }

}
