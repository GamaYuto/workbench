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
package workbench.gui.components;

import java.awt.Font;
import java.awt.FontMetrics;

import workbench.WbTestCase;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests that the height of the rows follows the font of the table,
 * e.g. when the result is zoomed with the mouse wheel.
 */
public class WbTableRowHeightTest
  extends WbTestCase
{
  public WbTableRowHeightTest()
  {
    super("WbTableRowHeightTest");
  }

  @Test
  public void testRowHeightFollowsFontSize()
  {
    WbTable table = new WbTable();
    Font base = table.getFont();

    int previous = 0;
    for (int size : new int[] {12, 18, 24, 36})
    {
      table.setFont(base.deriveFont((float)size));
      FontMetrics fm = table.getFontMetrics(table.getFont());
      int height = table.getRowHeight();
      assertTrue(height >= fm.getHeight() + 2, "text of size " + size + " would be cut off (row height " + height + ")");
      assertTrue(height > previous, "the rows must get higher with a bigger font (size " + size + ")");
      previous = height;
    }

    // and smaller again when the font is reduced
    table.setFont(base.deriveFont(12f));
    assertTrue(table.getRowHeight() < previous);
  }
}
