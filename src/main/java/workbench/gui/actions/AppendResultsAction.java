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
package workbench.gui.actions;

import javax.swing.JToggleButton;
import javax.swing.JToolBar;

import workbench.resource.IconMgr;

import workbench.gui.components.WbToolbarButton;
import workbench.gui.sql.SqlPanel;

/**
 * Action to toggle the if running statements should replace the current
 * result or add a new result tab to SqlPanel.
 *
 */
public class AppendResultsAction
  extends CheckBoxAction
{
  private final SqlPanel client;
  private JToggleButton toggleButton;

  public AppendResultsAction(SqlPanel panel)
  {
    super("MnuTxtToggleAppendResults", null);
    this.client = panel;
    this.setSwitchedOn(client.getAppendResults());
    this.setEnabled(false);
    this.setIcon("append_result");
  }

  @Override
  public void setSwitchedOn(boolean aFlag)
  {
    super.setSwitchedOn(aFlag);
    if (this.toggleButton != null)
    {
      this.toggleButton.setSelected(this.isSwitchedOn());
    }
    client.setAppendResults(this.isSwitchedOn());
  }

  public JToggleButton getButton()
  {
    if (this.toggleButton == null)
    {
      this.toggleButton = new JToggleButton(this);
      this.toggleButton.setText(null);
      this.toggleButton.setMargin(WbToolbarButton.SMALL_MARGIN);
      this.toggleButton.setIcon(IconMgr.getInstance().getToolbarIcon(getIconKey()));
      this.toggleButton.setSelected(this.isSwitchedOn());
    }
    return this.toggleButton;
  }

  @Override
  public void addToToolbar(JToolBar aToolbar)
  {
    aToolbar.add(this.getButton());
  }

}
