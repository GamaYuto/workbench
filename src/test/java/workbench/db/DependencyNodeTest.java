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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class DependencyNodeTest
{

  @Test
  public void testGetLevel()
  {
    TableIdentifier root = new TableIdentifier("root");
    DependencyNode rootNode = new DependencyNode(root);
    assertEquals(0, rootNode.getLevel());

    TableIdentifier child1 = new TableIdentifier("child1");
    DependencyNode cnode = rootNode.addChild(child1, "test");
    assertEquals(1, cnode.getLevel());

    TableIdentifier child2 = new TableIdentifier("child2");
    DependencyNode cnode2 = rootNode.addChild(child2, "test_2");
    assertEquals(1, cnode2.getLevel());

    TableIdentifier child3 = new TableIdentifier("child3");
    DependencyNode cnode3 = cnode2.addChild(child3, "test_3");
    assertEquals(2, cnode3.getLevel());

    DependencyNode f = rootNode.findNode(cnode3);
    assertNotNull(f);
    assertEquals(f, cnode3);
  }

}
