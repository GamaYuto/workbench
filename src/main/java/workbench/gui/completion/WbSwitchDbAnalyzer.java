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
package workbench.gui.completion;

import java.util.ArrayList;

import workbench.db.DbSwitcher;
import workbench.db.WbConnection;

public class WbSwitchDbAnalyzer
  extends BaseAnalyzer
{
  private final DbSwitcher switcher;

  public WbSwitchDbAnalyzer(WbConnection conn, String statement, int cursorPos)
  {
    super(conn, statement, cursorPos);
    switcher = DbSwitcher.Factory.createDatabaseSwitcher(dbConnection);
  }

  @Override
  protected void checkContext()
  {
    if (switcher != null && this.cursorPos > verb.length())
    {
      context = CONTEXT_VALUE_LIST;
    }
    else
    {
      context = NO_CONTEXT;
    }
  }

  @Override
  protected void buildResult()
  {
    if (context == CONTEXT_VALUE_LIST && switcher != null)
    {
      this.elements = new ArrayList<>(switcher.getAvailableDatabases(dbConnection));
    }
  }

  @Override
  public boolean allowMultiSelection()
  {
    return false;
  }

}
