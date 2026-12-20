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
package workbench.sql.wbcommands.console;

import java.sql.SQLException;

import workbench.db.ConnectionMgr;
import workbench.db.ProfileStorage;

import workbench.sql.SqlCommand;
import workbench.sql.StatementRunnerResult;

import workbench.util.ArgumentParser;
import workbench.util.ArgumentType;
import workbench.util.StringUtil;
import workbench.util.WbFile;

public class WbSaveProfiles
  extends SqlCommand
{
  public static final String VERB = "WbSaveProfiles";
  public static final String ARG_FILE_NAME = "file";

  public WbSaveProfiles()
  {
    super();
    this.cmdLine = new ArgumentParser();
    this.cmdLine.addArgument(ARG_FILE_NAME, ArgumentType.Filename);
  }

  @Override
  public StatementRunnerResult execute(String sql)
    throws SQLException, Exception
  {
    StatementRunnerResult result = new StatementRunnerResult();
    String args = getCommandLine(sql);
    cmdLine.parse(args);

    String fileName = cmdLine.getValue(ARG_FILE_NAME);
    if (StringUtil.isNotBlank(fileName))
    {
      WbFile newFile = new WbFile(fileName);
      ProfileStorage writer = ProfileStorage.Factory.getStorageHandler(newFile);
      try
      {
        writer.saveProfiles(ConnectionMgr.getInstance().getProfiles(), newFile);
        result.addMessageByKey("MsgProfilesSavedTo", newFile.getAbsolutePath());
        result.setSuccess();
      }
      catch (Exception ex)
      {
        result.addErrorMessage(ex.getMessage());
        result.setFailure();
      }
    }
    else
    {
      ConnectionMgr.getInstance().saveProfiles();
      result.addMessageByKey("MsgProfilesSaved");
      result.setSuccess();
    }
    return result;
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
  public boolean isWbCommand()
  {
    return true;
  }

}
