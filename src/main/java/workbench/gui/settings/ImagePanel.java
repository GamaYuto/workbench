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
package workbench.gui.settings;

import java.awt.*;

import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.ListCellRenderer;

import workbench.gui.WbSwingUtilities;

public class ImagePanel
  extends JPanel
  implements ListCellRenderer
{
  private Image image;
  private final Dimension dim = new Dimension(32,18);

  public ImagePanel()
  {
    setOpaque(true);
  }

  @Override
  public void paintComponent(Graphics g)
  {
    super.paintComponent(g);
    if (image != null)
    {
      g.drawImage(image, 0, 0, this);
    }
  }

  @Override
  public Dimension getPreferredSize()
  {
    return dim;
  }

  @Override
  public Dimension getMinimumSize()
  {
    return dim;
  }

  @Override
  public Component getListCellRendererComponent(JList list, Object value, int index, boolean isSelected, boolean cellHasFocus)
  {
    if (value instanceof LoadingImage li)
    {
      image = li.getImage();
    }
    else
    {
      image = null;
    }

    if (isSelected)
    {
      setBackground(list.getSelectionBackground());
      setForeground(list.getSelectionForeground());
    }
    else
    {
      setBackground(list.getBackground());
      setForeground(list.getForeground());
    }
    WbSwingUtilities.repaintLater(this);
    WbSwingUtilities.repaintLater(list);

    return this;
  }

}
