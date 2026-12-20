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
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.KeyStroke;

import workbench.resource.PlatformShortcuts;
import workbench.resource.ResourceMgr;

import workbench.gui.sql.SplitPaneExpander;

/**
 * Expand the editor in a SqlPanel to the full window size.
 *
 */
public class ExpandEditorAction
  extends WbAction
{
  private final SplitPaneExpander client;

  public ExpandEditorAction(SplitPaneExpander aClient)
  {
    super();
    this.client = aClient;
    this.initMenuDefinition("MnuTxtExpandEditor", KeyStroke.getKeyStroke(KeyEvent.VK_D, PlatformShortcuts.getDefaultModifier() | InputEvent.SHIFT_DOWN_MASK));
    this.setMenuItemName(ResourceMgr.MNU_TXT_VIEW);
    this.setIcon(null);
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    this.client.toggleUpperComponentExpand();
  }

  @Override
  public boolean useInToolbar()
  {
    return false;
  }
}
