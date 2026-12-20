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
import java.util.List;
import java.util.Set;

import workbench.db.TableIdentifier;
import workbench.db.WbConnection;
import workbench.db.objectcache.Namespace;

import workbench.sql.formatter.WbSqlFormatter;
import workbench.sql.lexer.SQLLexer;
import workbench.sql.lexer.SQLLexerFactory;
import workbench.sql.lexer.SQLToken;

import workbench.util.CollectionUtil;
import workbench.util.SqlUtil;
import workbench.util.StringUtil;
import workbench.util.TableAlias;

import static workbench.gui.completion.BaseAnalyzer.*;

/**
 * Analyze an UPDATE statement regarding the context for the auto-completion.
 */
public class UpdateAnalyzer
  extends BaseAnalyzer
{
  private static final Set<String> targetTableTerminal = CollectionUtil.caseInsensitiveSet("SET", "FROM", "WHERE");
  private static final Set<String> fromTerminal = CollectionUtil.caseInsensitiveSet("WHERE", "JOIN");
  private static final Set<String> joinTerminal = CollectionUtil.caseInsensitiveSet("WHERE", "ON");

  public UpdateAnalyzer(WbConnection conn, String statement, int cursorPos)
  {
    super(conn, statement, cursorPos);
  }

  @Override
  protected void checkContext()
  {
    checkOverwrite();

    final int IN_SET = 1;
    final int IN_UPDATE = 2;
    final int IN_WHERE = 3;
    final int IN_FROM = 4;

    int state = -1;
    String table = null;

    SQLLexer lexer = SQLLexerFactory.createLexer(dbConnection, sql);
    SQLToken t = lexer.getNextToken(false, false);
    SQLToken last = null;

    int fromStart = -1;
    int whereStart = -1;
    int joinStart = -1;

    TableAlias targetTable = null;

    // used for Postgres and SQL Server's "FROM" extension to the UPDATE statement
    List<TableAlias> joinedTables = new ArrayList<>();

    while (t != null)
    {
      if (t.getContents().equals("SET"))
      {
        if (table != null)
        {
          targetTable = new TableAlias(table);
          table = null;
        }
        if (cursorPos > t.getCharEnd())
        {
          state = IN_SET;
        }
      }
      else if (t.getContents().equalsIgnoreCase("WHERE"))
      {
        whereStart = t.getCharEnd();
      }
      else if (t.getContents().equals("UPDATE") || t.getContents().equals("ONLY"))
      {
        StringBuilder identifier = new StringBuilder();
        last = t;
        t = readTableReference(lexer, identifier, targetTableTerminal);
        if (!identifier.isEmpty())
        {
          targetTable = new TableAlias(identifier.toString());
        }

        if (cursorPos > t.getCharEnd())
        {
          state = IN_UPDATE;
        }
        // the next token has already been read by readTableReference();
        continue;
      }
      else if (t.getContents().equals("(") && last != null && last.getText().equalsIgnoreCase("ONLY"))
      {
        StringBuilder identifier = new StringBuilder();
        last = t;
        t = readTableReference(lexer, identifier, targetTableTerminal);
        if (!identifier.isEmpty())
        {
          targetTable = new TableAlias(identifier.toString());
        }
        // the next token has already been read by readTableReference();
        continue;
      }
      else if (t.getContents().equalsIgnoreCase("FROM") || t.getContents().equalsIgnoreCase("JOIN"))
      {
        StringBuilder identifier = new StringBuilder();
        last = t;

        Set<String> terminals;
        if (t.getContents().equalsIgnoreCase("FROM"))
        {
          terminals = fromTerminal;
          fromStart = t.getCharEnd();
        }
        else
        {
          terminals = joinTerminal;
          joinStart = t.getCharEnd();
        }
        t = readTableReference(lexer, identifier, terminals);
        if (!identifier.isEmpty())
        {
          TableAlias joinedTable = new TableAlias(identifier.toString());
          joinedTables.add(joinedTable);
        }
        continue;
      }
      last = t;
      t = lexer.getNextToken(false, false);
    }

    if (between(cursorPos, fromStart, whereStart) || between(cursorPos, fromStart, joinStart))
    {
      state = IN_FROM;
    }
    if (whereStart > -1 && cursorPos >= whereStart)
    {
      state = IN_WHERE;
    }

    if (state == IN_UPDATE)
    {
      context = CONTEXT_TABLE_LIST;
      this.namespaceForTableList = getNamespaceFromCurrentWord();
      if (isCurrentNameSpaceCatalog())
      {
        this.namespaceForTableList = new Namespace(null, namespaceForTableList.toString());
        context = CONTEXT_SCHEMA_LIST;
      }
    }
    else if (state == IN_SET)
    {
      // "inside" the SET and after the WHERE we always need the column list
      context = CONTEXT_COLUMN_LIST;
      String name = getQualifierLeftOfCursor();
      if (StringUtil.isEmpty(name))
      {
        if (targetTable != null)
        {
          tableForColumnList = new TableIdentifier(targetTable.getObjectName(), dbConnection);
          fkMarker = checkFkLookup();
        }
      }
      else
      {
        TableAlias currentTable = findAlias(name, joinedTables);
        if (currentTable != null)
        {
          tableForColumnList = new TableIdentifier(currentTable.getObjectName(), dbConnection);
          fkMarker = checkFkLookup();
        }
      }
    }
    else if ((state == IN_FROM || state == IN_WHERE) && !joinedTables.isEmpty())
    {
      String name = getQualifierLeftOfCursor();
      TableAlias currentTable = findAlias(name, joinedTables);
      if (currentTable != null)
      {
        context = CONTEXT_COLUMN_LIST;
        tableForColumnList = new TableIdentifier(currentTable.getObjectName(), dbConnection);
      }
      else
      {
        context = CONTEXT_TABLE_LIST;
      }
    }
  }

  /**
   * Package visible for testing purposes.
   */
  String getCurrentColumn()
  {
    List<ColumnInfo> columns = getColumns();
    for (ColumnInfo col : columns)
    {
      if (cursorPos >= col.valueStartPos && cursorPos <= col.valueEndPos)
      {
        return col.name;
      }
    }
    return null;
  }

  /**
   * Package visible for testing purposes.
   */
  List<ColumnInfo> getColumns()
  {
    List<ColumnInfo> result = new ArrayList<>();

    SQLLexer lexer = SQLLexerFactory.createLexer(dbConnection, sql);
    SQLToken t = lexer.getNextToken(false, false);
    SQLToken lastToken = null;
    boolean inColumns = false;
    boolean nextIsColumn = false;

    while (t != null)
    {
      String text = t.getContents();

      if (inColumns)
      {
        if (WbSqlFormatter.SET_TERMINAL.contains(text))
        {
          nextIsColumn = true;
          ColumnInfo last = (result.size() > 0 ? result.get(result.size()-1) : null);
          if (last != null && last.valueEndPos == 0)
          {
            last.valueEndPos = t.getCharBegin();
          }
        }
        else if (nextIsColumn && !t.isReservedWord())
        {
          ColumnInfo col = new ColumnInfo();
          col.name = text;
          col.valueStartPos = 0;
          col.valueEndPos = 0;
          result.add(col);
          nextIsColumn = false;
        }
        else if (text.equals(","))
        {
          nextIsColumn = true;
          ColumnInfo last = (result.size() > 0 ? result.get(result.size()-1) : null);
          if (last != null)
          {
            last.valueEndPos = t.getCharBegin();
          }
        }
        else if (t.isLiteral() && (lastToken != null && lastToken.getText().equals("=")))
        {
          ColumnInfo last = (result.size() > 0 ? result.get(result.size()-1) : null);
          if (last != null)
          {
            last.valueEndPos = t.getCharEnd();
          }
        }
        else if (t.isOperator())
        {
          nextIsColumn = false;
          ColumnInfo last = (result.size() > 0 ? result.get(result.size()-1) : null);
          if (last != null)
          {
            last.valueStartPos = t.getCharEnd();
          }
        }
      }
      else if (text.equalsIgnoreCase("SET"))
      {
        inColumns = true;
        nextIsColumn = true;
      }

      lastToken = t;
      t = lexer.getNextToken(false, false);
    }

    // deal with a dangling operator at the end of the statement (e.g. "where foo = ")
    if (inColumns && lastToken != null && lastToken.isOperator())
    {
      ColumnInfo last = (result.size() > 0 ? result.get(result.size()-1) : null);
      // if the value for the last column does not have "an end", assume it ends with the statement
      if (last != null && last.valueEndPos == 0)
      {
        last.valueEndPos = sql.length();
      }
    }
    return result;
  }

  protected SQLToken readTableReference(SQLLexer lexer, StringBuilder result, Set<String> terminalVerbs)
  {
    SQLToken t = lexer.getNextToken(false, true);
    while (t != null)
    {
      if (terminalVerbs.contains(t.getContents())) break;
      result.append(t.getText());
      t = lexer.getNextToken(false, true);
    }
    return t;
  }

  @Override
  public List<TableAlias> getTables()
  {
    TableAlias table = SqlUtil.getUpdateTable(this.sql, dbConnection);
    List<TableAlias> result = new ArrayList<>(1);
    result.add(table);
    return result;
  }

  class ColumnInfo
  {
    String name;
    int valueStartPos;
    int valueEndPos;

    @Override
    public String toString()
    {
      return "Column: " + name + ", value from: " + valueStartPos + " to: " + valueEndPos;
    }
  }

}
