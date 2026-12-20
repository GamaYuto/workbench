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
package workbench.util;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class FixedSizeListTest
{

  @Test
  public void testList()
  {
    FixedSizeList<String> list = new FixedSizeList<>(5);
    list.addEntry("One");
    list.addEntry("Two");
    list.addEntry("Three");
    list.addEntry("Four");
    list.addEntry("Five");

    assertEquals(5, list.size());

    list.addEntry("Six");
    assertEquals(5, list.size());

    String firstEntry = list.getFirst();
    assertEquals("Six", firstEntry);

    // Should put "Three" at the "top"
    list.addEntry("Three");
    firstEntry = list.getFirst();
    assertEquals("Three", firstEntry);
    assertEquals(5, list.size());

    int index = 0;
    for (String entry : list.getEntries())
    {
      if (index == 0)
      {
        assertEquals("Three", entry);
      }
      else if (index == 1)
      {
        assertEquals("Six", entry);
      }
      else if (index == 2)
      {
        assertEquals("Five", entry);
      }
      else if (index == 3)
      {
        assertEquals("Four", entry);
      }
      else if (index == 4)
      {
        assertEquals("Two", entry);
      }
      index++;
    }

    List<String> t = CollectionUtil.arrayList("one", "two", "three");
    list = new FixedSizeList<>(5);
    list.addAll(t);
    assertEquals("one", list.get(0));
  }
}
