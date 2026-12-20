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
import java.util.ArrayList;
import java.util.List;

import workbench.interfaces.ExecutionController;
import workbench.interfaces.TableSearchConsumer;
import workbench.resource.ResourceMgr;
import workbench.resource.Settings;

import workbench.db.JdbcUtils;
import workbench.db.TableIdentifier;
import workbench.db.search.ClientSideTableSearcher;
import workbench.db.search.ServerSideTableSearcher;
import workbench.db.search.TableDataSearcher;

import workbench.storage.DataStore;
import workbench.storage.RowActionMonitor;
import workbench.storage.filter.ColumnComparator;
import workbench.storage.filter.ContainsComparator;
import workbench.storage.filter.IsNullComparator;
import workbench.storage.filter.RegExComparator;
import workbench.storage.filter.StartsWithComparator;
import workbench.storage.filter.StringEqualsComparator;

import workbench.sql.SqlCommand;
import workbench.sql.StatementRunnerResult;

import workbench.util.ArgumentParser;
import workbench.util.ArgumentType;
import workbench.util.CollectionUtil;
import workbench.util.StringUtil;

/**
 * A class to search for text in all columns of all tables.
 * <br/>
 * This SQL commands parses the input and then uses either a {@link ClientSideTableSearcher}
 * or a {@link ServerSideTableSearcher} to do the search.
 */
public class WbGrepData
  extends SqlCommand
  implements TableSearchConsumer
{
  public static final String VERB = "WbGrepData";
  public static final String ARG_EXPRESSION = "searchValue";
  public static final String ARG_RETRIEVE_CLOBS = "retrieveCLOB";
  public static final String ARG_RETRIEVE_BLOBS = "retrieveBLOB";
  public static final String ARG_IGNORE_CASE = "ignoreCase";

  public static final String ARG_COMPARATOR = "compareType";
  public static final String ARG_COLUMNS = "columns";
  public static final String ARG_BLOB_ENCODING = "treatBlobAs";
  public static final String ARG_SUMMARY_ONLY = "summaryOnly";
  public static final String ARG_MATCHED_COLS = "matchedColumnsOnly";
  public static final String ARG_SERVER_SEARCH = "serverSearch";
  public static final String ARG_SQL_OPERATOR = "sqlOperator";

  private TableDataSearcher searcher;
  private StatementRunnerResult searchResult;
  private int foundTables;
  private List<String> searchedTables;

  public WbGrepData()
  {
    super();
    this.isUpdatingCommand = false;

    cmdLine = new ArgumentParser();
    cmdLine.addArgument(CommonArgs.ARG_TABLES, ArgumentType.TableArgument);
    cmdLine.addArgument(CommonArgs.ARG_EXCLUDE_TABLES, ArgumentType.TableArgument);
    cmdLine.addArgument(CommonArgs.ARG_TYPES, ArgumentType.ObjectTypeArgument);
    cmdLine.addArgument(ARG_IGNORE_CASE, ArgumentType.BoolArgument);
    cmdLine.addArgument(ARG_RETRIEVE_CLOBS, ArgumentType.BoolSwitch);
    cmdLine.addArgument(ARG_RETRIEVE_BLOBS, ArgumentType.BoolSwitch);
    cmdLine.addArgument(ARG_SUMMARY_ONLY, ArgumentType.BoolSwitch);
    cmdLine.addArgument(ARG_MATCHED_COLS, ArgumentType.BoolSwitch);
    cmdLine.addArgument(ARG_SERVER_SEARCH, ArgumentType.BoolArgument);
    cmdLine.addArgument(ARG_SQL_OPERATOR, ArgumentType.BoolArgument);
    cmdLine.addArgument(ARG_EXPRESSION);
    cmdLine.addArgument(ARG_COLUMNS);
    cmdLine.addArgument(ARG_BLOB_ENCODING, StringUtil.stringToList(Settings.getInstance().getPopularEncodings(), ",", true, true));
    cmdLine.addArgument(ARG_COMPARATOR, CollectionUtil.arrayList("equals", "startsWith", "contains", "matches", "isNull"));
  }

  @Override
  public String getVerb()
  {
    return VERB;
  }

  @Override
  public StatementRunnerResult execute(String sql)
    throws SQLException
  {
    searchResult = new StatementRunnerResult(messageLogger);
    String args = getCommandLine(sql);
    cmdLine.parse(args);

    if (displayHelp(searchResult))
    {
      return searchResult;
    }

    if (cmdLine.hasUnknownArguments())
    {
      setUnknownMessage(searchResult, cmdLine, ResourceMgr.getString("ErrDataSearchWrongParms"));
      return searchResult;
    }

    String searchValue = cmdLine.getValue(ARG_EXPRESSION);
    boolean needSearchValue = true;

    String tableNames = cmdLine.getValue(CommonArgs.ARG_TABLES);
    String excludeTables = cmdLine.getValue(CommonArgs.ARG_EXCLUDE_TABLES);

    if (StringUtil.isBlank(tableNames))
    {
      tableNames = "%";
    }

    String[] types = SourceTableArgument.parseTypes(cmdLine.getValue(CommonArgs.ARG_TYPES), currentConnection) ;
    SourceTableArgument parser = new SourceTableArgument(tableNames, excludeTables, null, types, currentConnection);

    List<TableIdentifier> tables = parser.getTables();

    boolean useClientSearcher = !cmdLine.getBoolean(ARG_SERVER_SEARCH, false);
    boolean ignoreCase = cmdLine.getBoolean(ARG_IGNORE_CASE, true);
    if (useClientSearcher)
    {
      if (Settings.getInstance().getBoolProperty("workbench.searchdata.warn.buffer", true) &&
          JdbcUtils.driverMightBufferResults(currentConnection))
      {
        ExecutionController controller = this.runner.getExecutionController();
        boolean goOn = controller.confirmExecution(ResourceMgr.getString("MsgTableSearchBuffered"), null, null);
        if (!goOn)
        {
          searchResult.addErrorMessageByKey("MsgStatementCancelled");
          return searchResult;
        }
      }

      ClientSideTableSearcher clientSearcher = new ClientSideTableSearcher();
      if (cmdLine.isArgPresent(ARG_BLOB_ENCODING))
      {
        String encoding = cmdLine.getValue(ARG_BLOB_ENCODING);
        clientSearcher.setTreatBlobAsText(StringUtil.isNotBlank(encoding), encoding);
      }
      else
      {
        clientSearcher.setRetrieveBLOBs(cmdLine.getBoolean(ARG_RETRIEVE_BLOBS, false));
      }
      clientSearcher.setIncludeCLOBs(cmdLine.getBoolean(ARG_RETRIEVE_CLOBS, true));

      String comparatorType = cmdLine.getValue(ARG_COMPARATOR);
      if (StringUtil.isBlank(comparatorType))
      {
        comparatorType = "contains";
      }

      ColumnComparator comp = null;
      if ("equals".equalsIgnoreCase(comparatorType))
      {
        comp = new StringEqualsComparator();
      }
      else if ("startsWith".equalsIgnoreCase(comparatorType))
      {
        comp = new StartsWithComparator();
      }
      else if ("matches".equalsIgnoreCase(comparatorType))
      {
        comp = new RegExComparator();
      }
      else if ("isnull".equalsIgnoreCase(comparatorType))
      {
        comp = new IsNullComparator();
        needSearchValue = false;
      }
      else
      {
        comp = new ContainsComparator();
      }

      if (needSearchValue && StringUtil.isBlank(searchValue))
      {
        searchResult.addMessageByKey("ErrDataSearchValueReq");
        searchResult.addErrorMessageByKey("ErrDataSearchWrongParms");
        return searchResult;
      }

      List<String> columns = cmdLine.getListValue(ARG_COLUMNS);
      clientSearcher.setComparator(comp);
      clientSearcher.setCriteria(searchValue, ignoreCase, columns);
      clientSearcher.setShowOnlyMatchedColumns(cmdLine.getBoolean(ARG_MATCHED_COLS));
      searcher = clientSearcher;
    }
    else
    {
      ServerSideTableSearcher serverSearcher = new ServerSideTableSearcher();
      serverSearcher.setRetrieveLobColumns(cmdLine.getBoolean(ARG_RETRIEVE_CLOBS, true));
      serverSearcher.setCriteria(searchValue, ignoreCase);
      serverSearcher.setSearchOperator(cmdLine.getValue(ARG_SQL_OPERATOR));
      searcher = serverSearcher;
    }
    searcher.setConsumer(this);
    searcher.setConnection(currentConnection);
    searcher.setTableNames(tables);

    if (rowMonitor != null)
    {
      rowMonitor.setMonitorType(RowActionMonitor.MONITOR_PROCESS);
    }

    searchResult.setSuccess();
    searcher.search();

    StringBuilder summary = new StringBuilder(searchedTables.size() * 20);
    summary.append(ResourceMgr.getString("MsgSearchedTables"));
    for (String table : searchedTables)
    {
      summary.append("\n  ");
      summary.append(table);
    }
    summary.append('\n');
    searchResult.addMessage(summary.toString());
    String msg = ResourceMgr.getFormattedString("MsgSearchDataFinished", searchedTables.size(), foundTables);
    searchResult.addMessage(msg);

    return searchResult;
  }

  @Override
  public void cancel()
    throws SQLException
  {
    super.cancel();
    if (searcher != null)
    {
      searcher.cancelSearch();
    }
  }

  @Override
  public void done()
  {
    super.done();
    searcher = null;
  }

  @Override
  public void setCurrentTable(String tableName, String query, long number, long totalObjects)
  {
    if (rowMonitor != null)
    {
      rowMonitor.setCurrentObject(tableName, number, totalObjects);
    }
  }

  @Override
  public void error(String msg)
  {
    searchResult.addMessage(msg);
    searchResult.setFailure();
  }

  @Override
  public void tableSearched(TableIdentifier table, DataStore result)
  {
    searchedTables.add(table.getTableName());
    if (result != null && result.getRowCount() > 0)
    {
      result.resetStatus();
      result.setGeneratingFilter(searcher.getSearchExpression());
      searchResult.addDataStore(result);
      foundTables ++;
    }
  }

  @Override
  public void setStatusText(String message)
  {
    if (rowMonitor != null)
    {
      rowMonitor.setCurrentObject(message, -1, -1);
    }
  }

  @Override
  public void searchStarted()
  {
    if (rowMonitor != null)
    {
      // clear the status display
      rowMonitor.jobFinished();
    }
    searchedTables = new ArrayList<>(50);
    foundTables = 0;
  }

  @Override
  public void searchEnded()
  {
    if (rowMonitor != null)
    {
      rowMonitor.jobFinished();
    }
  }

  @Override
  public boolean isWbCommand()
  {
    return true;
  }

  @Override
  public boolean shouldEndTransaction()
  {
    return true;
  }

}
