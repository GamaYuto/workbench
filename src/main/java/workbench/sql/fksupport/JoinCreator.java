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
package workbench.sql.fksupport;

import java.sql.SQLException;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import workbench.resource.GeneratedIdentifierCase;
import workbench.resource.Settings;

import workbench.db.WbConnection;

import workbench.gui.completion.BaseAnalyzer;
import workbench.gui.completion.StatementContext;

import workbench.sql.lexer.SQLLexer;
import workbench.sql.lexer.SQLLexerFactory;
import workbench.sql.lexer.SQLToken;
import workbench.sql.syntax.SqlKeywordHelper;

import workbench.util.SqlUtil;
import workbench.util.StringUtil;
import workbench.util.TableAlias;

/**
 * A class to automatically create the needed joins between tables.
 * <br/>
 * Based on the current cursor position the passed SQL will be analyzed, the
 * join tables extraced and the correct join condition generated.
 * <br/>
 * Currently this is limited to two tables, multi-table JOIN ... ON clauses are not supported.
 * <br/>
 * In statements with mutiple JOIN conditions, always the last two tables are joined.
 * <br/>
 * Sub-Selects are not supported.
 *
 */
public class JoinCreator
{
  private String sql;
  private final WbConnection connection;
  private int cursorPos;
  private Map<Integer, TableAlias> tablePositions;
  private final Set<String> keywords;
  private boolean preferUsingOperator;
  private boolean alwaysUseParenthesis;
  private GeneratedIdentifierCase keywordCase;
  private GeneratedIdentifierCase identifierCase;

  public JoinCreator(String statement, int positionInStatement, WbConnection dbConn)
  {
    this.connection = dbConn;
    SqlKeywordHelper helper = new SqlKeywordHelper(connection);
    keywords = helper.getKeywords();
    int realPos = setSql(statement, positionInStatement);
    setCursorPosition(realPos);
    preferUsingOperator = Settings.getInstance().getJoinCompletionPreferUSING();
    alwaysUseParenthesis = Settings.getInstance().getJoinCompletionUseParens();
    identifierCase = Settings.getInstance().getFormatterIdentifierCase();
    keywordCase =  Settings.getInstance().getFormatterKeywordsCase();
  }

  public WbConnection getConnection()
  {
    return connection;
  }

  public void setKeywordCase(GeneratedIdentifierCase kwCase)
  {
    this.keywordCase = kwCase;
  }

  public void setIdentifierCase(GeneratedIdentifierCase idCase)
  {
    this.identifierCase = idCase;
  }

  public void setAlwaysUseParenthesis(boolean flag)
  {
    alwaysUseParenthesis = flag;
  }

  public void setPreferUsingOperator(boolean flag)
  {
    this.preferUsingOperator = flag;
  }

  public final void setCursorPosition(int position)
  {
    cursorPos = position;
    retrieveTablePositions();
  }

  /**
   * Parse the given SQL for potential sub-selects
   * @param sqlToUse the sql from the editor
   * @param position the position of the cursor in the passed statement
   * @return the positioin of the cursor in the statement that is used for analysis
   */
  private int setSql(String sqlToUse, int position)
  {
    StatementContext context = new StatementContext(connection, sqlToUse, position, false);
    BaseAnalyzer analyzer = context.getAnalyzer();
    if (analyzer == null)
    {
      // for some reason the StatementContext could not handle the statement
      // so try the basic statement anyway
      this.sql = sqlToUse;
      return position;
    }
    this.sql = analyzer.getAnalyzedSql();
    return analyzer.getCursorPosition();
  }

  public List<JoinCondition> getJoinConditions()
    throws SQLException
  {
    TableAlias joinTable = getJoinTable();
    return getJoinConditions(joinTable);
  }

  public List<JoinCondition> getJoinConditions(TableAlias joinTable)
    throws SQLException
  {
    TableAlias joinedTable = getJoinedTable();
    if (joinTable == null || joinedTable == null) return Collections.emptyList();

    JoinColumnsDetector detector = new JoinColumnsDetector(connection, joinTable, joinedTable);
    detector.setPreferUsingOperator(preferUsingOperator);
    detector.setKeywordCase(keywordCase);
    detector.setIdentifierCase(identifierCase);
    detector.setAlwaysUseParentheses(alwaysUseParenthesis);

    return detector.getJoinConditions();
  }

  public String getJoinCondition(JoinCondition joinCondition)
    throws SQLException
  {
    String currentWord = StringUtil.findWordLeftOfCursor(sql, cursorPos);
    boolean whiteSpaceAtLeft = isWhitespaceAtCursor();
    boolean includeOperator = true;

    if ("ON".equalsIgnoreCase(currentWord) || "USING".equalsIgnoreCase(currentWord))
    {
      includeOperator = false;
    }

    joinCondition.setPreferUsingOperator(preferUsingOperator);
    joinCondition.setUseParentheses(alwaysUseParenthesis);
    String condition = joinCondition.getJoinCondition(includeOperator, connection.getMetadata());

    if (!whiteSpaceAtLeft)
    {
      condition = " " + condition;
    }
    return condition;
  }

  private boolean isWhitespaceAtCursor()
  {
    if (cursorPos > 0)
    {
      char c = sql.charAt(cursorPos - 1);
      return Character.isWhitespace(c);
    }
    return false;
  }

  public List<TableAlias> getPossibleJoinTables()
  {
    Integer index = getTableIndexBeforeCursor();
    if (index == null) return Collections.emptyList();

    return tablePositions.entrySet()
      .stream()
      .filter(e -> e.getKey() < index)
      .map(e -> e.getValue()).toList();
  }

  public TableAlias getJoinTable()
  {
    Integer pos = getTableIndexBeforeCursor();
    if (pos == null) return null;

    Integer nextTableIndex = getFirstTableLeftOfPosition(pos - 1);
    if (nextTableIndex == null) return null;
    return tablePositions.get(nextTableIndex);
  }

  public TableAlias getJoinedTable()
  {
    Integer pos = getTableIndexBeforeCursor();
    if (pos != null)
    {
      return tablePositions.get(pos);
    }
    return null;
  }

  private Integer getTableIndexBeforeCursor()
  {
    return getFirstTableLeftOfPosition(cursorPos);
  }
  private Integer getFirstTableLeftOfPosition(int pos)
  {
    // returns the highest index position that is smaller than the cursor position
    return tablePositions.keySet().stream()
      .filter(i -> i < pos)
      .sorted(Comparator.reverseOrder())
      .findFirst().orElse(null);
  }

  private void retrieveTablePositions()
  {
    tablePositions = new TreeMap<>();
    SQLLexer lexer = SQLLexerFactory.createLexer(connection, sql);
    int bracketCount = 0;

    boolean nextIsTable = false;
    Set<String> joinKeywords = SqlUtil.getJoinKeyWords();

    SQLToken token = lexer.getNextToken(false, false);
    while (token != null)
    {
      String value = token.getContents();
      if ("(".equals(value))
      {
        bracketCount ++;
      }
      else if (")".equals(value))
      {
        bracketCount --;
      }
      else if (bracketCount == 0)
      {
        if (nextIsTable)
        {
          StringBuilder name = new StringBuilder();
          int currentStart = token.getCharBegin();
          SQLToken next = collectIdentifier(name, lexer, token);

          while (next != null && (next.getText().equalsIgnoreCase("AS") || next.isWhiteSpace()))
          {
            next = lexer.getNextToken(false, false);
          }
          TableAlias tbl = new TableAlias(name.toString());
          if (next != null && !next.isReservedWord())
          {
            tbl.setAlias(next.getText());
          }
          tablePositions.put(currentStart, tbl);
          nextIsTable = false;
          token = next;
          continue;
        }
        else if(value.equals("FROM"))
        {
          nextIsTable = true;
        }
        else if (joinKeywords.contains(value))
        {
          nextIsTable = true;
        }
        else
        {
          nextIsTable = false;
        }
      }
      token = lexer.getNextToken(false, false);
    }
  }

  private SQLToken collectIdentifier(StringBuilder result, SQLLexer lexer, SQLToken current)
  {
    result.append(current.getText());
    SQLToken previous = null;
    while (current != null)
    {
      previous = current;
      current = lexer.getNextToken(false, true);

      if (current == null) break;
      if (current.isWhiteSpace() && !tokensEndsWithDelimiter(previous)) break;

      result.append(current.getText());
    }
    return current;
  }

  private boolean tokensEndsWithDelimiter(SQLToken token)
  {
    if (token == null) return false;
    char schemaSeparator = SqlUtil.getSchemaSeparator(connection);
    return StringUtil.endsWith(token.getText(), schemaSeparator);
  }
}
