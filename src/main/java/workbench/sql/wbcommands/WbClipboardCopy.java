/*
 * This file is part of SQL Workbench/J, http://www.sql-workbench.net
 *
 * Copyright 2002-2013, Thomas Kellerer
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
package workbench.sql.wbcommands;

import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.StringSelection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;

import workbench.AppArguments;
import workbench.interfaces.ResultSetConsumer;
import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.db.ColumnIdentifier;

import workbench.storage.DataStore;

import workbench.sql.SqlCommand;
import workbench.sql.StatementRunnerResult;

import workbench.util.ArgumentParser;
import workbench.util.ArgumentType;
import workbench.util.CollectionUtil;
import workbench.util.StringUtil;

public class WbClipboardCopy
  extends SqlCommand
  implements ResultSetConsumer
{
  public static final String VERB = "WbClipboardCopy";
  public static final String PARAM_COLUMNS = "columns";
  public static final String ARG_QUERY = "query";

  private final Set<String> columnsToCopy = CollectionUtil.caseInsensitiveSet();
  private String delimiter;
  private boolean showResults;

  public WbClipboardCopy()
  {
    super();
    cmdLine = new ArgumentParser();
    cmdLine.addArgument(PARAM_COLUMNS, ArgumentType.StringArgument);
    cmdLine.addArgument(AppArguments.ARG_DISPLAY_RESULT, ArgumentType.BoolArgument);
    cmdLine.addArgument(ARG_QUERY);
    CommonArgs.addDelimiterParameter(cmdLine);
    ConditionCheck.addParameters(cmdLine);
  }

  @Override
  public StatementRunnerResult execute(String sql)
    throws SQLException
  {
    StatementRunnerResult result = createResult(sql);

    if (displayHelp(result))
    {
      return result;
    }

    if (!checkConditions(result))
    {
      return result;
    }

    String args = getCommandLine(sql);
    cmdLine.parse(args);

    showResults = cmdLine.getBoolean(AppArguments.ARG_DISPLAY_RESULT, true);
    delimiter = cmdLine.getEscapedString(CommonArgs.ARG_DELIM, " ");

    List<String> columns = cmdLine.getListValue(PARAM_COLUMNS);

    columnsToCopy.clear();

    if (CollectionUtil.isNonEmpty(columns))
    {
      for (String col : columns)
      {
        if (StringUtil.equalString("*", col))
        {
          columnsToCopy.clear();
          break;
        }

        if (StringUtil.isNotBlank(col))
        {
          columnsToCopy.add(StringUtil.trim(col));
        }
      }
    }
    else
    {
      // default -> copy all columns
      columnsToCopy.add("*");
    }

    String query = cmdLine.getValue(ARG_QUERY);
    if (StringUtil.isBlank(query))
    {
      runner.setConsumer(this);
      return result;
    }

    try
    {
      currentStatement = currentConnection.createStatementForQuery();
      ResultSet rs = currentStatement.executeQuery(query);
      processResults(result, true, rs);
      if (isCancelled)
      {
        result.addMessageByKey("MsgStatementCancelled");
      }
      else
      {
        consumeResult(result);
      }
    }
    catch (Exception ex)
    {
      LogMgr.logError(new CallerInfo(){}, "Could not run query", ex);
      result.addErrorMessage(ex);
    }
    return result;
  }

  @Override
  public void consumeResult(StatementRunnerResult toConsume)
  {
    if (toConsume == null) return;
    
    if (!toConsume.hasDataStores())
    {
      toConsume.setConsumed(true);
      return;
    }

    StringBuilder content = new StringBuilder();
    for (DataStore ds : toConsume.getDataStores())
    {
      copyDatastore(content, ds);
    }

    if (content.length() > 0)
    {
      try
      {
        Clipboard clp = Toolkit.getDefaultToolkit().getSystemClipboard();
        StringSelection sel = new StringSelection(content.toString());
        clp.setContents(sel, sel);
      }
      catch (Exception ex)
      {
        LogMgr.logError(new CallerInfo(){}, "Could not copy data to clipboard", ex);
        toConsume.addErrorMessage(ex);
      }
      toConsume.addMessageByKey("MsgContentCopied", content.length());
    }

    if (!showResults)
    {
      toConsume.clearResultData();
    }
  }

  private void copyDatastore(StringBuilder content, DataStore ds)
  {
    for (int row = 0; row < ds.getRowCount(); row++)
    {
      if (content.length() > 0)
      {
        content.append(StringUtil.LINE_TERMINATOR);
      }

      boolean firstColumn = true;
      for (ColumnIdentifier col : ds.getColumns())
      {
        if (shouldCopyColumn(col))
        {
          if (delimiter != null && !firstColumn)
          {
            content.append(delimiter);
          }
          String value = StringUtil.coalesce(ds.getValueAsString(row, col.getColumnName()), "");
          content.append(value);
          firstColumn = false;
        }
      }
    }
  }

  private boolean shouldCopyColumn(ColumnIdentifier col)
  {
    if (CollectionUtil.isEmpty(columnsToCopy) || columnsToCopy.contains("*")) return true;
    return columnsToCopy.contains(col.getColumnName()) || columnsToCopy.contains(String.valueOf(col.getPosition()));
  }

  @Override
  public boolean ignoreMaxRows()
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

  @Override
  public boolean consumesJdbcResultSets()
  {
    return false;
  }


}
