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

import workbench.interfaces.Reloadable;

public class ReloadAction
  extends WbAction
{
  private final Reloadable client;
  private boolean ctrlPressed;

  public ReloadAction(Reloadable aClient)
  {
    super();
    this.client = aClient;
    this.initMenuDefinition("TxtReload");
    this.setIcon("refresh");
  }

  public boolean ctrlPressed()
  {
    return ctrlPressed;
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    this.ctrlPressed = isCtrlPressed(e) && invokedByMouse(e);
    this.client.reload();
  }

  @Override
  public boolean allowDuplicate()
  {
    return false;
  }

  @Override
  public boolean useInToolbar()
  {
    return false;
  }
}
