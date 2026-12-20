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

import workbench.gui.sql.DwPanel;
import workbench.gui.sql.SqlPanel;

public class SetResultReadOnlyAction
  extends CheckBoxAction
{
  private final SqlPanel panel;
  private final int tabIndex;

  public SetResultReadOnlyAction(SqlPanel sqlPanel, int index)
  {
    super("MnuTxtSetResultReadOnly");
    this.panel = sqlPanel;
    this.tabIndex = index;
    DwPanel result = panel.getResultAt(tabIndex);
    boolean isReadOnly = result != null && result.isReadOnly();
    setSwitchedOn(isReadOnly);
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    boolean isReadOnly = panel.toggleReadOnly(tabIndex);
    this.setSwitchedOn(isReadOnly);
  }

  @Override
  public boolean useInToolbar()
  {
    return false;
  }

}
