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
package workbench.dbms.ibm;

import java.util.List;

import workbench.util.CollectionUtil;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class Db2SearchPathTest
{
  public Db2SearchPathTest()
  {
  }

  @Test
  public void testParseResult()
  {
    Db2SearchPath reader = new Db2SearchPath();
    List<String> entries = CollectionUtil.arrayList("*LBL");
    List<String> result = reader.parseResult(entries);
    assertTrue(result.isEmpty());
    entries = CollectionUtil.arrayList("one, two");
    result = reader.parseResult(entries);
    assertEquals(2, result.size());
  }
}
