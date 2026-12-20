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

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class GrantItemTest
{

  @Test
  public void testEquals()
  {
    GrantItem g1 = new GrantItem("testuser", "DELETE", false);
    GrantItem g2 = new GrantItem("testuser", "DELETE", false);

    assertTrue(g1.equals(g2));

    g1 = new GrantItem("testuser", "DELETE", true);
    g2 = new GrantItem("testuser", "DELETE", false);

    assertFalse(g1.equals(g2));

    g1 = new GrantItem("someuser", "DELETE", false);
    g2 = new GrantItem("testuser", "DELETE", false);

    assertFalse(g1.equals(g2));

    g1 = new GrantItem("testuser", "INSERT", false);
    g2 = new GrantItem("testuser", "DELETE", false);

    assertFalse(g1.equals(g2));

    Set<GrantItem> grants = new HashSet<>();
    g1 = new GrantItem("testuser", "DELETE", true);
    g2 = new GrantItem("testuser", "DELETE", false);
    grants.add(g1);
    grants.add(g2);
    assertEquals(2, grants.size());

    // This should not be added as it is equal to g2
    grants.add(new GrantItem("testuser", "DELETE", false));
    assertEquals(2, grants.size());
  }


}
