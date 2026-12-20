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
package workbench.gui.actions.clipboard;

import java.awt.event.ActionEvent;

import workbench.gui.actions.WbAction;
import workbench.gui.components.ClipBoardCopier;
import workbench.gui.components.WbTable;

import static java.util.Objects.*;

/**
 * Action to copy all values of a column to the clipboard
 *
 * @author Andreas Krist
 */
public class CopyAllColumnValuesAction
  extends WbAction
{
  private static final long serialVersionUID=5433513843703540824L;
  private final WbTable client;
  private final String columnName;

  public CopyAllColumnValuesAction(WbTable aClient, String labelKey, String columnName)
  {
    super();
    this.client=requireNonNull(aClient, "A table must be provided");
    this.columnName=requireNonNull(columnName, "A column name must be provied");

    isConfigurable=false;
    initMenuDefinition(requireNonNull(labelKey, "A labelKey must be provided"));
    removeIcon();
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    var copier = new ClipBoardCopier(this.client);
    copier.copyColumnValues(columnName);
  }

  @Override
  public boolean useInToolbar()
  {
    return false;
  }
}
