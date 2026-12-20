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
package workbench.sql.wbcommands;

import java.sql.SQLException;

import workbench.sql.SqlCommand;
import workbench.sql.StatementRunnerResult;


/**
 * Restore the original connection in a script.
 * 
 */
public class WbRestoreConnection
  extends SqlCommand
{
  public static final String VERB = "WbRestoreConnection";

  public WbRestoreConnection()
  {
    super();
  }

  @Override
  public String getVerb()
  {
    return VERB;
  }

  @Override
  protected boolean isConnectionRequired()
  {
    return false;
  }

  @Override
  public StatementRunnerResult execute(String aSql)
    throws SQLException, Exception
  {
    StatementRunnerResult result = new StatementRunnerResult();
    boolean restored = runner.restoreMainConnection();
    if (restored)
    {
      result.addMessageByKey("MsgConnectedTo", runner.getConnection().getDisplayString());
    }
    else
    {
      result.addMessageByKey("MsgConnNotRestored", runner.getConnection().getDisplayString());
    }
    result.setSuccess();

    return result;
  }

  @Override
  public boolean isWbCommand()
  {
    return true;
  }

}
