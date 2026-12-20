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

import java.awt.event.ActionEvent;

import workbench.gui.sql.SqlPanel;

public class ToggleCmdModeAction
  extends CheckBoxAction
{
  private SqlPanel panel;

  public ToggleCmdModeAction(SqlPanel sqlPanel)
  {
    super("MnuTxtToggleCmdMode");
    panel = sqlPanel;
    boolean cmdEnabled = panel.isCmdModeEnabled();
    setSwitchedOn(cmdEnabled);
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    boolean isCmdMode = this.isSwitchedOn();
    panel.setCmdlineMode(!isCmdMode);
    this.setSwitchedOn(!isCmdMode);
  }

  @Override
  public boolean useInToolbar()
  {
    return false;
  }
}
