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
package workbench.gui.menu;

import javax.swing.JPopupMenu;

import workbench.interfaces.ClipboardSupport;

import workbench.gui.actions.WbAction;
import workbench.gui.actions.clipboard.CopyAction;
import workbench.gui.actions.clipboard.CutAction;
import workbench.gui.actions.clipboard.PasteAction;
import workbench.gui.components.WbMenu;

/**
 * A popup menu with the usual Cut, Copy and Paste entries for text fields.
 *
 */
public class CutCopyPastePopup
  extends JPopupMenu
{
  private final CopyAction copy;
  private final PasteAction paste;
  private final CutAction cut;

  public CutCopyPastePopup(ClipboardSupport aClient)
  {
    super();
    this.cut = new CutAction(aClient);
    this.add(cut.getMenuItem());
    this.copy = new CopyAction(aClient);
    this.add(this.copy.getMenuItem());
    this.paste = new PasteAction(aClient);
    this.add(this.paste.getMenuItem());
  }

  public void addAction(WbAction anAction, boolean withSep)
  {
    if (withSep) this.addSeparator();
    this.add(anAction.getMenuItem());
  }

  public WbAction getCopyAction()
  {
    return this.copy;
  }

  public WbAction getCutAction()
  {
    return this.cut;
  }

  public WbAction getPasteAction()
  {
    return this.paste;
  }

  public void dispose()
  {
    WbMenu.disposeMenu(this);
  }

}
