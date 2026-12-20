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

import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;

import workbench.resource.ResourceMgr;

import workbench.gui.components.WbTable;
import workbench.gui.filter.DefineFilterExpressionPanel;
import workbench.gui.filter.FilterDefinitionManager;

/**
 * Filter data from a WbTable.
 *
 */
public class FilterDataAction
  extends WbAction
  implements TableModelListener
{
  private WbTable client;
  private final FilterDefinitionManager filterMgr;

  public FilterDataAction(WbTable aClient, FilterDefinitionManager filterManager)
  {
    super();
    this.filterMgr = filterManager;
    this.setClient(aClient);
    this.initMenuDefinition("MnuTxtFilter");
    this.setIcon("filter");
    this.setMenuItemName(ResourceMgr.MNU_TXT_DATA);
    this.setEnabled(false);
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    DefineFilterExpressionPanel.showDialog(this.client, filterMgr);
  }

  @Override
  public void tableChanged(TableModelEvent tableModelEvent)
  {
    this.setEnabled(this.client.getLastFilter() != null || this.client.getRowCount() > 0);
  }

  public final void setClient(WbTable c)
  {
    if (this.client != null)
    {
      this.client.removeTableModelListener(this);
    }
    this.client = c;
    if (this.client != null)
    {
      this.client.addTableModelListener(this);
    }
  }

}
