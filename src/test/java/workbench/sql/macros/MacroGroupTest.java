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
package workbench.sql.macros;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class MacroGroupTest
{

  @Test
  public void testCreateCopy()
  {
    MacroGroup group = new MacroGroup("Default Group");
    group.setSortOrder(2);
    group.setTooltip("Stuff");
    group.setVisibleInMenu(false);
    group.setVisibleInPopup(false);

    group.addMacro(new MacroDefinition("one", "test one"));
    group.resetModified();

    MacroGroup copy = group.createCopy();
    assertFalse(copy.isModified());
    assertFalse(copy.isVisibleInMenu());
    assertFalse(copy.isVisibleInPopup());
    assertEquals(2, copy.getSortOrder());
    assertEquals(1, copy.getSize());
    assertEquals("Stuff", copy.getTooltip());

    group = new MacroGroup("Another Group");
    group.resetModified();
    group.setTooltip("Foo");
    assertTrue(group.isModified());
  }
}
