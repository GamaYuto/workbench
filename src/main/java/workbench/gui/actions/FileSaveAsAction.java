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

import workbench.interfaces.TextFileContainer;
import workbench.resource.ResourceMgr;

/**
 * Save the current file in the SQL Editor with a new name.
 *
 */
public class FileSaveAsAction
  extends WbAction
{
  private final TextFileContainer client;

  public FileSaveAsAction(TextFileContainer aClient)
  {
    super();
    this.client = aClient;
    this.initMenuDefinition("MnuTxtFileSaveAs");
    this.setMenuItemName(ResourceMgr.MNU_TXT_FILE);
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    this.client.saveFile();
  }
}
