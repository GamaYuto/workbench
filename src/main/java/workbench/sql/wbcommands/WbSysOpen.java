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

import java.awt.Desktop;
import java.sql.SQLException;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;
import workbench.resource.ResourceMgr;

import workbench.sql.SqlCommand;
import workbench.sql.StatementRunnerResult;

import workbench.util.ArgumentParser;
import workbench.util.WbFile;

/**
 * A workbench command to delegate the opening of a file to the operating system.
 */
public class WbSysOpen
  extends SqlCommand
{
  public static final String VERB = "WbSysOpen";

  public WbSysOpen()
  {
    super();
    cmdLine = new ArgumentParser();
  }

  @Override
  public StatementRunnerResult execute(String sql)
    throws SQLException
  {
    StatementRunnerResult result = new StatementRunnerResult(sql);
    WbFile doc = evaluateFileArgument(getCommandLine(sql));
    if (doc == null)
    {
      result.setFailure();
      result.addMessageByKey("ErrSysOpenNoParm");
      return result;
    }

    if (!doc.exists())
    {
      result.setFailure();
      result.addMessageByKey("ErrFileNotFound", doc.getFullPath());
      return result;
    }

    try
    {
      Desktop.getDesktop().open(doc);
      result.setSuccess();
    }
    catch (Exception ex)
    {
      LogMgr.logError(new CallerInfo(){}, "Could not open file " + doc.getFullpathForLogging(), ex);
      result.setFailure();
      result.addErrorMessageByKey(ResourceMgr.getFormattedString("ErrFileOpen", doc.getFullPath()));
    }
    return result;
  }

  @Override
  protected boolean isConnectionRequired()
  {
    return false;
  }

  @Override
  public String getVerb()
  {
    return VERB;
  }

  @Override
  public boolean isWbCommand()
  {
    return true;
  }
}
