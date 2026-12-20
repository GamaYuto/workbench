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
package workbench.gui.profiles;

import java.awt.event.ActionEvent;

import javax.swing.event.TreeSelectionEvent;
import javax.swing.event.TreeSelectionListener;

import workbench.gui.actions.WbAction;

public class RenameGroupAction
  extends WbAction
  implements TreeSelectionListener
{
  private final ProfileTree client;

  public RenameGroupAction(ProfileTree panel)
  {
    super();
    this.client = panel;
    this.client.addTreeSelectionListener(this);
    this.initMenuDefinition("LblRenameProfileGroup");
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    client.renameGroup();
  }

  @Override
  public void valueChanged(TreeSelectionEvent e)
  {
    this.setEnabled(client.onlyGroupSelected());
  }

}
