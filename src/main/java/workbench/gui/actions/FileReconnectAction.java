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

import workbench.db.ConnectionProfile;

import workbench.gui.MainWindow;

import workbench.util.WbThread;

import static workbench.gui.actions.WbAction.*;

/**
 * Re-Connect the current window.
 *
 */
public class FileReconnectAction
  extends WbAction
{
  private final MainWindow window;

  public FileReconnectAction(MainWindow aWindow)
  {
    super();
    this.window = aWindow;
    this.initMenuDefinition("MnuTxtReconnect");
    setEnabled(false);
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    LogMgr.logDebug(new CallerInfo(){}, "Initiating reconnect.");
    ConnectionProfile profile = window.getCurrentProfile();

    // reset any temporary URL
    profile.resetTemporaryUrl();

    WbThread.startVirtualThread("Reconnect", () ->
    {
      boolean reloadWorkspace = false;
      window.disconnect(false, false, true, true);
      if (invokedByMouse(e) && isCtrlPressed(e))
      {
        reloadWorkspace = true;
      }
      window.connectTo(profile, true, reloadWorkspace);
    });
  }

}
