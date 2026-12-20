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

import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;

import javax.swing.JComponent;
import javax.swing.JTextField;

public class TextFieldWidthAdjuster
{

  public void adjustAllFields(JComponent container)
  {
    Component[] children = container.getComponents();
    if (children == null) return;
    for (Component c : children)
    {
      if (c instanceof JTextField tf)
      {
        adjustField(tf);
      }
    }
  }

  public void adjustField(JTextField field)
  {
    Font font = field.getFont();
    if (font != null)
    {
      FontMetrics fm = field.getFontMetrics(font);
      if (fm != null)
      {
        int width = fm.charWidth('M');
        Dimension preferred = field.getPreferredSize();
        int height = 0;
        if (preferred != null)
        {
          height = (int)preferred.getHeight();
        }
        else
        {
          height = fm.getMaxDescent() + fm.getMaxAscent();
        }
        int columns = field.getColumns();
        Dimension min = new Dimension(width * columns + 1, height);
        field.setMinimumSize(min);
      }
    }
  }
}
