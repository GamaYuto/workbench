/*
 * This file is part of SQL Workbench/J, http://www.sql-workbench.net
 *
 * Copyright 2002-2026 Thomas Kellerer
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at.
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * To contact the author please send an email to: support@sql-workbench.net
 *
 */
package workbench.sql.commands;

import java.sql.SQLException;
import java.util.Set;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.sql.SqlCommand;
import workbench.sql.StatementRunnerResult;
import workbench.sql.lexer.SQLLexer;
import workbench.sql.lexer.SQLLexerFactory;
import workbench.sql.lexer.SQLToken;

import workbench.util.CollectionUtil;
import workbench.util.ExceptionUtil;
import workbench.util.StringUtil;

/**
 * An implementation of the SET command for SQL Anywhere to ignore certain options.
 *
 * The ignored options are client side options for isql that are not supported by SQL Workbench/J.
 *
 */
public class SqlAnywhereSetCommand
  extends SqlCommand
{
  private final Set<String> optionsToIgnore = CollectionUtil.caseInsensitiveSet(
    "echo", "auto_refetch", "bell", "command_delimiter", "commit_on_exit",
    "default_isql_encoding", "input_format", "isql_allow_read_client_file", "isql_allow_write_client_file",
    "isql_command_timing", "isql_escape_character", "isql_field_separator", "isql_print_result_set",
    "isql_quote", "nulls", "on_error", "output_format", "output_length", "output_nulls", "truncation_length");

  @Override
  public StatementRunnerResult execute(String sql)
    throws SQLException
  {
    StatementRunnerResult result = new StatementRunnerResult(sql);

    String command = null;
    try
    {
      SQLLexer l = SQLLexerFactory.createLexer(currentConnection, sql);
      SQLToken t = l.getNextToken(false, false); // ignore the verb

      t = l.getNextToken(false, false);
      Set<String> modifiers = CollectionUtil.caseInsensitiveSet("existing", "temporary");
      while (t != null && modifiers.contains(t.getText()))
      {
        t = l.getNextToken(false, false);
      }

      if (t != null)
      {
        command = t.getContents();
      }

      String optionName = "";
      String optionParameter = "";
      boolean handled = false;

      if (t != null && "option".equalsIgnoreCase(command))
      {
        // This is the option's name
        t = l.getNextToken(false, false);
        if (t != null) optionName = t.getText().toLowerCase();
        t = l.getNextToken(false, false);
        if (t != null) optionParameter = t.getText();
        handled = handleSetOption(result, optionName, optionParameter);
      }

      if (!handled)
      {
        result = super.execute(sql);
      }
    }
    catch (Exception e)
    {
      LogMgr.logError(new CallerInfo(){}, "Could not parse statement", e);
      result = new StatementRunnerResult();
      result.addErrorMessage(ExceptionUtil.getDisplay(e));
    }
    return result;
  }

  private boolean handleSetOption(StatementRunnerResult result, String optionName, String optionParameter)
  {
    boolean handled = false;
    if ("auto_commit".equals(optionName))
    {
      result = SetCommand.setAutocommit(currentConnection, optionParameter);
      handled = true;
    }
    else if ("isql_maximum_displayed_rows".equals(optionName))
    {
      if ("all".equalsIgnoreCase(optionParameter))
      {
        this.runner.setMaxRows(-1);
      }
      else
      {
        int rows = StringUtil.getIntValue(optionParameter, -1);
        this.runner.setMaxRows(rows);
        result.addMessageByKey("MsgSetSuccess", optionName, rows);
      }
      result.setSuccess();
      handled = true;
    }
    else if (optionsToIgnore.contains(optionName))
    {
      result.addMessageByKey("MsgCommandIgnored", result.getSourceCommand().trim());
      result.setWarning();
      handled = true;
    }
    return handled;
  }

  @Override
  public String getVerb()
  {
    return SetCommand.VERB;
  }

}
