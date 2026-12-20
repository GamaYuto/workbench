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
import workbench.resource.Settings;

import workbench.db.ConnectionProfile;

import workbench.gui.MainWindow;
import workbench.gui.WbSwingUtilities;
import workbench.gui.tools.DataPumper;

/**
 * Action to display the DataPumper window.
 *
 * @see workbench.gui.tools.DataPumper
 */
public class DataPumperAction
  extends WbAction
{
  private final MainWindow parent;

  public DataPumperAction(MainWindow win)
  {
    super();
    this.initMenuDefinition("MnuTxtDataPumper");
    this.setMenuItemName(ResourceMgr.MNU_TXT_TOOLS);
    this.setIcon("datapumper");
    this.parent = win;
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    if (parent != null)
    {
      WbSwingUtilities.showWaitCursor(parent);
    }
    try
    {
      ConnectionProfile profile = null;
      if (parent != null && Settings.getInstance().getAutoConnectDataPumper())
      {
        profile = parent.getCurrentProfile();
      }
      DataPumper p = new DataPumper(profile, null);
      p.showWindow(parent);
    }
    finally
    {
      if (parent != null) WbSwingUtilities.showDefaultCursor(parent);
    }
  }

}
