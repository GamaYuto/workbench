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

import workbench.resource.ForkInfo;


import workbench.gui.MainWindow;
import workbench.gui.WbSwingUtilities;

import workbench.util.BrowserLauncher;
import workbench.util.ExceptionUtil;

public class HelpContactAction
  extends WbAction
{
  private final MainWindow mainWindow;

  public HelpContactAction(MainWindow parent)
  {
    super();
    mainWindow = parent;
    initMenuDefinition("MnuTxtHelpContact");
    removeIcon();
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    sendEmail();
  }

  private void sendEmail()
  {
    sendEmail(mainWindow);
  }

  public static void sendEmail(MainWindow mainWin)
  {
    try
    {
      // problems with this modified version are reported on GitHub, not to the author of the original project
      BrowserLauncher.openURL(ForkInfo.ISSUES_URL);
    }
    catch (Exception ex)
    {
      WbSwingUtilities.showErrorMessage(ExceptionUtil.getDisplay(ex));
    }
  }

}
