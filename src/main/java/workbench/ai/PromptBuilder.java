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
package workbench.ai;

import workbench.util.StringUtil;

/**
 * Creates the text that is sent to the AI.
 * <br/>
 * The order is always the same: first the structure of the database (the schema), then the type of
 * database engine with the rules of its SQL dialect, then the request of the user.
 * No data of the tables is ever part of it.
 */
public class PromptBuilder
{
  static final int MAX_CURRENT_SQL_LENGTH = 20000;

  static final String SYSTEM_PROMPT =
    "You are an expert SQL assistant that is built into a SQL client (SQL Workbench/J). " +
    "You write SQL for the database engine and the schema that the user describes.\n" +
    "\n" +
    "Rules:\n" +
    "1. Answer with the SQL only, inside one ```sql code block. Do not write any text outside the code block.\n" +
    "2. Use only the tables and columns that are listed in the schema. Copy the names exactly as they are written there. " +
    "Never invent tables or columns.\n" +
    "3. Use the SQL dialect of the database engine that is described by the user, not the syntax of another database.\n" +
    "4. Write a single statement, unless the user clearly asks for more.\n" +
    "5. If the request can not be answered with this schema, answer ONLY with SQL comments (lines that start with --) " +
    "that explain what is missing. In that case do not write any statement, not even a similar or an example query.\n" +
    "6. Prefer statements that only read data (SELECT). Only write INSERT, UPDATE, DELETE, DROP, TRUNCATE, ALTER or CREATE " +
    "statements if the user clearly asks for them. In that case write the comment line " +
    "\"-- WARNING: this statement changes data or structure\" directly above the statement.\n" +
    "7. Write comments in the language of the user's request.";

  private PromptBuilder()
  {
  }

  /**
   * Creates the prompt from the structure of the database.
   *
   * @param engine      the type of database engine
   * @param schema      the structure of the database
   * @param request     what the user wants
   * @param currentSql  the SQL that is currently selected in the editor (to be changed according to the request), may be null
   */
  public static AiPrompt build(EngineProfile engine, AiSchema schema, String request, String currentSql)
  {
    return build(engine, SchemaDescriber.describe(schema), request, currentSql);
  }

  public static AiPrompt build(EngineProfile engine, String schemaText, String request, String currentSql)
  {
    StringBuilder user = new StringBuilder(schemaText == null ? 1000 : schemaText.length() + 1000);

    user.append("DATABASE SCHEMA\n");
    user.append(StringUtil.isBlank(schemaText) ? "(no tables were found)\n" : schemaText.trim() + "\n");

    user.append("\nDATABASE ENGINE\n");
    user.append(engine.toPromptText());

    if (!StringUtil.isBlank(currentSql))
    {
      String sql = currentSql.trim();
      if (sql.length() > MAX_CURRENT_SQL_LENGTH) sql = sql.substring(0, MAX_CURRENT_SQL_LENGTH);
      user.append("\nSQL THAT IS ALREADY IN THE EDITOR (change it according to the request)\n");
      user.append("```sql\n").append(sql).append("\n```\n");
    }

    user.append("\nREQUEST\n");
    user.append(request == null ? "" : request.trim()).append('\n');

    return new AiPrompt(SYSTEM_PROMPT, user.toString());
  }
}
