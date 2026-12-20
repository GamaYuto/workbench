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

import workbench.resource.ResourceMgr;

import workbench.gui.sql.SqlPanel;

/**
 * Show the messages panel of the SqlPanel.
 *
 */
public class ViewMessageLogAction
  extends WbAction
{
  private final SqlPanel panel;

  /**
   * Creates a new instance of ViewMessageLogAction
   */
  public ViewMessageLogAction(SqlPanel p)
  {
    super();
    this.panel = p;
    this.initMenuDefinition("MnuTxtSelectMsgLog");
    this.setMenuItemName(ResourceMgr.MNU_TXT_VIEW);
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    panel.showLogPanel();
  }

  @Override
  public boolean useInToolbar()
  {
    return false;
  }
}
