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
import workbench.gui.sql.ResultCloseFilter;
import workbench.gui.sql.SqlPanel;

public class CloseOtherResultsAction
  extends WbAction
{
  private final SqlPanel client;
  private final int tabIndex;

  public CloseOtherResultsAction(SqlPanel panel, int index)
  {
    client = panel;
    tabIndex = index;
    initMenuDefinition("MnuTxtCloseOtherResults");
    this.setEnabled(client.getResultTabCount() > 2);
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    final DwPanel toKeep = client.getResultAt(tabIndex);
    ResultCloseFilter filter = (DwPanel panel, int panelIndex) -> toKeep != panel;
    client.closeSelectedResults(filter);
  }

}
