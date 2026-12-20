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

import javax.swing.JSplitPane;

import workbench.gui.WbSwingUtilities;

public class SplitPaneExpander
{
  private final JSplitPane contentPanel;
  private int lastDivider = -1;
  private boolean upperPartExpanded;
  private boolean lowerPartExpanded;

  public SplitPaneExpander(JSplitPane client)
  {
    this.contentPanel = client;
  }

  public boolean isUpperPartExpanded()
  {
    int location = contentPanel.getDividerLocation();
    return location >= contentPanel.getHeight() - contentPanel.getDividerSize();
  }

  public void undoExpand()
  {
    int newLocation = -1;

    if (lastDivider != -1)
    {
      newLocation = lastDivider;
    }
    else if (contentPanel.getLastDividerLocation() > -1)
    {
      newLocation = contentPanel.getLastDividerLocation();
    }
    else
    {
      newLocation = this.contentPanel.getHeight() / 2;
    }
    this.contentPanel.setDividerLocation(newLocation);
    this.lastDivider = -1;
    repaintClient();
  }

  public void toggleUpperComponentExpand()
  {
    if (upperPartExpanded)
    {
      undoExpand();
      upperPartExpanded = false;
    }
    else
    {
      if (!lowerPartExpanded)
      {
        lastDivider = this.contentPanel.getDividerLocation();
      }
      this.contentPanel.setDividerLocation(this.contentPanel.getHeight());
      upperPartExpanded = true;
    }
    this.lowerPartExpanded = false;
    contentPanel.invalidate();
  }

  public void toggleLowerComponentExpand()
  {
    if (this.lowerPartExpanded)
    {
      undoExpand();
      lowerPartExpanded = false;
    }
    else
    {
      if (!upperPartExpanded)
      {
        lastDivider = this.contentPanel.getDividerLocation();
      }
      this.contentPanel.setDividerLocation(0);
      this.lowerPartExpanded = true;
    }
    this.upperPartExpanded = false;
    contentPanel.invalidate();
  }

  private void repaintClient()
  {
    WbSwingUtilities.invokeLater(contentPanel::validate);
  }
}
