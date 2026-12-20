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
package workbench.gui.sql;

import java.util.ArrayList;
import java.util.List;

import javax.swing.Icon;
import javax.swing.JTabbedPane;

import workbench.resource.IconMgr;

import workbench.gui.components.CompoundIcon;

public class TabIconManager
{
  private final JTabbedPane pane;

  public TabIconManager(JTabbedPane pane)
  {
    this.pane = pane;
  }

  public void addIcon(int tabIndex, String iconKey)
  {
    Icon toAdd = IconMgr.getInstance().getLabelIcon(iconKey);
    if (iconSetAt(tabIndex, toAdd)) return;

    Icon currentIcon = pane.getIconAt(tabIndex);
    if (currentIcon == null)
    {
      pane.setIconAt(tabIndex, toAdd);
    }
    else if (currentIcon instanceof CompoundIcon ci)
    {
      CompoundIcon newIcon = new CompoundIcon(CompoundIcon.Axis.X_AXIS, ci.getGap(), ci, toAdd);
      pane.setIconAt(tabIndex, newIcon);
    }
    else
    {
      int gap = (int)(toAdd.getIconWidth() / 5);
      CompoundIcon newIcon = new CompoundIcon(CompoundIcon.Axis.X_AXIS, gap, currentIcon, toAdd);
      pane.setIconAt(tabIndex, newIcon);
    }
  }

  public void removeIcon(int tabIndex, String iconKey)
  {
    Icon toRemove = IconMgr.getInstance().getLabelIcon(iconKey);
    if (!iconSetAt(tabIndex, toRemove)) return;

    Icon currentIcon = pane.getIconAt(tabIndex);
    if (IconMgr.iconsAreEqual(toRemove, currentIcon))
    {
      pane.setIconAt(tabIndex, null);
      return;
    }

    if (currentIcon instanceof CompoundIcon ci)
    {
      int numIcons = ci.getIconCount();
      List<Icon> newIcons = new ArrayList<>();
      for (int i=0; i < numIcons; i++)
      {
        if (ci.getIcon(i) != toRemove)
        {
          newIcons.add(ci.getIcon(i));
        }
      }
      if (newIcons.size() == 1)
      {
        pane.setIconAt(tabIndex, newIcons.get(0));
      }
      else
      {
        Icon[] iconList = newIcons.toArray(Icon[]::new);
        CompoundIcon newIcon = new CompoundIcon(CompoundIcon.Axis.X_AXIS, ci.getGap(), iconList);
        pane.setIconAt(tabIndex, newIcon);
      }
    }
  }


  private boolean iconSetAt(int tabIndex, Icon toTest)
  {
    Icon currentIcon = pane.getIconAt(tabIndex);
    if (currentIcon == null) return false;
    if (currentIcon == toTest) return true;
    if (currentIcon instanceof CompoundIcon icon)
    {
      return icon.contains(toTest);
    }
    return false;
  }


}
