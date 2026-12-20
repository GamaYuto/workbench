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
package workbench.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.db.DBID;
import workbench.db.WbConnection;

import workbench.dbms.oracle.OracleUtils;

import workbench.sql.lexer.SQLLexer;
import workbench.sql.lexer.SQLLexerFactory;
import workbench.sql.lexer.SQLToken;
import workbench.sql.parser.ParserType;

public class DdlObjectInfo
{
  private String objectType;
  private final List<String> objectNames = new ArrayList<>();
  private final Set<String> knownDBMSTypes = CollectionUtil.caseInsensitiveSet();

  public DdlObjectInfo(CharSequence sql)
  {
    parseSQL(sql, ParserType.Standard, DBID.Unknown);
  }

  public DdlObjectInfo(CharSequence sql, ParserType type)
  {
    parseSQL(sql, type, dbIdFromParser(type));
  }

  public DdlObjectInfo(CharSequence sql, WbConnection conn)
  {
    if (conn != null && conn.getDbSettings() != null)
    {
      knownDBMSTypes.addAll(conn.getDbSettings().getAdditionalDDLTypeNames());
    }
    parseSQL(sql, conn);
  }

  @Override
  public String toString()
  {
    return "Type: " + objectType + ", name: " + getObjectName();
  }

  public void setObjectType(String newType)
  {
    this.objectType = newType;
  }

  public String getDisplayType()
  {
    if ("USER MAPPING".equalsIgnoreCase(objectType))
    {
      return "USER MAPPING for";
    }
    return StringUtil.capitalize(objectType);
  }

  public boolean isValid()
  {
    return objectType != null;
  }

  public String getObjectType()
  {
    return objectType;
  }

  public List<String> getObjectNames()
  {
    return Collections.unmodifiableList(objectNames);
  }

  public String getObjectName()
  {
    if (objectNames.isEmpty()) return null;
    if (objectNames.size() == 1) return objectNames.get(0);
    return objectNames.stream().collect(Collectors.joining(", "));
  }

  private void parseSQL(CharSequence sql, WbConnection conn)
  {
    ParserType type = ParserType.getTypeFromConnection(conn);
    parseSQL(sql, type, DBID.fromConnection(conn));
  }

  private boolean isKnownType(String type)
  {
    return SqlUtil.getKnownTypes().contains(type) || knownDBMSTypes.contains(type);
  }

  private void parseSQL(CharSequence sql, ParserType type, DBID dbid)
  {
    SQLLexer lexer = SQLLexerFactory.createLexer(type, sql);
    SQLToken t = lexer.getNextToken(false, false);
    objectNames.clear();

    if (t == null) return;
    String verb = t.getContents();
    Set<String> verbs = CollectionUtil.caseInsensitiveSet("DROP", "RECREATE", "ALTER", "ANALYZE", "TRUNCATE");

    if (!verb.startsWith("CREATE") && !verbs.contains(verb)) return;

    try
    {
      boolean typeFound = false;
      SQLToken token = lexer.getNextToken(false, false);
      while (token != null)
      {
        String c = token.getContents();
        if (isKnownType(c))
        {
          typeFound = true;
          this.objectType = c.toUpperCase();
          break;
        }
        token = lexer.getNextToken(false, false);
      }

      if (!typeFound) return;

      // if a type was found we assume the next keyword is the name
      if (!SqlUtil.getTypesWithoutNames().contains(this.objectType))
      {
        token = lexer.getNextToken(false, false);
        if (token == null) return;
        String content = token.getContents();

        if (DBID.SQL_Anywhere == dbid && "DATABASE".equalsIgnoreCase(objectType) && "VARIABLE".equalsIgnoreCase(content))
        {
          this.objectType = content.toUpperCase();
          token = lexer.getNextToken(false, false);
          if (token == null) return;
          content = token.getContents();
        }

        // For PostgreSQL
        if (type == ParserType.Postgres && content.equalsIgnoreCase("CONCURRENTLY"))
        {
          token = lexer.getNextToken(false, false);
          if (token == null) return;
          content = token.getContents();
        }

        if (content.equals("IF NOT EXISTS") || content.equals("IF EXISTS") || content.equals(OracleUtils.KEYWORD_EDITIONABLE))
        {
          token = lexer.getNextToken(false, false);
          if (token == null) return;
          content = token.getContents();
        }

        if (type == ParserType.Postgres && objectType.equals("USER MAPPING") && content.equalsIgnoreCase("FOR"))
        {
          token = lexer.getNextToken(false, false);
          if (token == null) return;
          content = token.getContents();
        }

        if (type == ParserType.Postgres && "DROP".equalsIgnoreCase(verb))
        {
          parsePgDropNames(lexer, token);
          return;
        }

        if ("TRUNCATE".equalsIgnoreCase(verb))
        {
          parseTruncate(lexer, token);
          return;
        }

        SQLToken next = lexer.getNextToken(false, false);
        if (next != null && next.getContents().equals("."))
        {
          next = lexer.getNextToken(false, false);
          if (next != null) token = next;
        }

        if ("CREATE".equalsIgnoreCase(verb) &&
            this.objectType.equalsIgnoreCase("index") &&
            token.getContents().equalsIgnoreCase("ON"))
        {
          // this is for unnamed CREATE INDEX in Postgres to avoid the message
          // Index "ON" created.
          this.objectNames.clear();
        }
        else
        {
          if (next != null && token.getContents().endsWith("."))
          {
            this.objectNames.add(SqlUtil.removeObjectQuotes(token.getContents()) + SqlUtil.removeObjectQuotes(next.getContents()));
          }
          else
          {
            this.objectNames.add(SqlUtil.removeObjectQuotes(token.getContents()));
          }
        }
      }
    }
    catch (Exception e)
    {
      LogMgr.logError(new CallerInfo(){}, "Error finding object info for SQL: " + sql, e);
      this.objectNames.clear();
      this.objectType = null;
    }
  }

  private void parseTruncate(SQLLexer lexer, SQLToken token)
  {
    if (token == null) return;
    Set<String> skipTokens = CollectionUtil.caseInsensitiveSet("ONLY"); // for Postgres
    // mainly for Postgres and Oracle
    Set<String> endOfTables = CollectionUtil.caseInsensitiveSet(
      "RESTART", "CONTINUE", "IDENTITY", "CASCADE", "RESTRICT",
      "DROP", "PURGE", "PRESERVE", "REUSE", ";");

    parseListeOfNames(lexer, token, endOfTables, skipTokens);
  }

  private void parsePgDropNames(SQLLexer lexer, SQLToken current)
  {
    Set<String> end = CollectionUtil.caseInsensitiveSet("CASCADE", "FOR", "RESTRICT", "WITH", "ON", "SERVER", "LANGUAGE", ";");
    parseListeOfNames(lexer, current, end, Collections.emptySet());
  }

  private void parseListeOfNames(SQLLexer lexer, SQLToken current, Set<String> end, Set<String> skipTokens)
  {
    String currentName = "";
    while (current != null)
    {
      if (end.contains(current.getText()) )
      {
        break;
      }
      String text = current.getText();
      if (!skipTokens.contains(text))
      {
        if (",".equals(text))
        {
          this.objectNames.add(currentName);
          currentName = "";
        }
        else
        {
          currentName += text;
        }
      }
      current = lexer.getNextToken(false, false);

    }
    if (!currentName.isBlank())
    {
      this.objectNames.add(currentName);
    }
  }

  private DBID dbIdFromParser(ParserType parser)
  {
    return
      switch (parser)
      {
        case Firebird -> DBID.Firebird;
        case Postgres -> DBID.Postgres;
        case Oracle -> DBID.Oracle;
        case SqlServer -> DBID.SQL_Server;
        case MySQL -> DBID.MySQL;
        default -> DBID.Unknown;
      };
  }
}
