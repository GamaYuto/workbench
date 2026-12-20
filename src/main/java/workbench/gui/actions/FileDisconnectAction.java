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

import workbench.log.CallerInfo;
import workbench.log.LogMgr;
import workbench.resource.ResourceMgr;

import workbench.gui.MainWindow;
import workbench.gui.WbSwingUtilities;

/**
 * Disconnect the current window.
 *
 */
public class FileDisconnectAction
  extends WbAction
{
  private final MainWindow window;

  public FileDisconnectAction(MainWindow aWindow)
  {
    super();
    this.window = aWindow;
    this.initMenuDefinition("MnuTxtDisconnect");
    setEnabled(false);
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    LogMgr.logDebug(new CallerInfo(){}, "Initiating disconnect.");
    if (isCtrlPressed(e) && invokedByMouse(e))
    {
      boolean doIt = WbSwingUtilities.getYesNo(window, ResourceMgr.getString("MsgAbortWarning"));

      if (doIt)
      {
        window.forceDisconnect();
      }
    }
    else
    {
      window.disconnect(true, true, true, true);
    }
  }
}
