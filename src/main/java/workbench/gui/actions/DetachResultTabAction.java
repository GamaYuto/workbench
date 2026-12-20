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

import java.awt.EventQueue;
import java.awt.event.ActionEvent;

import workbench.gui.sql.DetachedResultWindow;
import workbench.gui.sql.DwPanel;
import workbench.gui.sql.SqlPanel;

/**
 * An action to detach the the currently selected result tab of a SqlPanel and open it in a separate window.
 *
 */
public class DetachResultTabAction
  extends WbAction
{
  private final SqlPanel panel;
  private final int tabIndex;

  public DetachResultTabAction(SqlPanel sqlPanel, int index)
  {
    super();
    panel = sqlPanel;
    tabIndex = index;
    this.initMenuDefinition("MnuTxtDetachResult");
    this.setIcon(null);
    this.setEnabled(panel.getCurrentResult() != null);
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    final DwPanel result = panel.getResultAt(tabIndex);
    if (result == null) return;

    if (result.getTable() == null) return;
    if (result.getDataStore() == null) return;

    final int timer = panel.getRefreshMgr().getRefreshPeriod(result);
    panel.removeCurrentResult();

    EventQueue.invokeLater(() ->
    {
      DetachedResultWindow window = new DetachedResultWindow(result, panel);
      if (timer > 0)
      {
        window.refreshAutomatically(timer);
      }
      window.showWindow();
    });

  }

  @Override
  public boolean useInToolbar()
  {
    return false;
  }
}
