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
package workbench.sql.parser;

import workbench.sql.DelimiterDefinition;
import workbench.sql.lexer.SQLToken;

/**
 * A DelimiterTester is a Visitor that is called by the ScriptParser while a script is processed.
 *
 * The DelimiterTester can dynamically change the current statement delimiter according to the
 * context during the parsing phase.
 *
 * This is e.g. used to detect when Oracle's alternate delimiter needs to be used.
 */
public interface DelimiterTester
{
  void setAlternateDelimiter(DelimiterDefinition delimiter);
  void setDelimiter(DelimiterDefinition delimiter);

  void currentToken(SQLToken token, boolean isStartOfStatement);

  DelimiterDefinition getCurrentDelimiter();

  void statementFinished();

  boolean supportsMixedDelimiters();
  boolean supportsSingleLineStatements();
  boolean isSingleLineStatement(SQLToken token, boolean isStartOfLine);
  void lineEnd();

  static DelimiterTester createInstance(ParserType type)
  {
    switch (type)
    {
      case Oracle:
        return new OracleDelimiterTester();
      case Postgres:
        return new PostgresDelimiterTester();
      case MySQL:
      case Firebird:
        return new DynamicDelimiterTester();
      case Standard:
        return new ShortIncludeDelimiterTester();
      case SqlServer:
        // Don't use @ for WbInclude for SQL Server as that conflicts with parameter prefix
        return null;
    }
    return null;
  }
}
