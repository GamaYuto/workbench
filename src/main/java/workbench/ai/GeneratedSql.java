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
 * The SQL that the AI wrote for a request.
 */
public class GeneratedSql
{
  private final String sql;
  private final String answer;
  private final String serviceName;
  private final String model;

  public GeneratedSql(String sql, String answer, String serviceName, String model)
  {
    this.sql = sql == null ? "" : sql.trim();
    this.answer = answer;
    this.serviceName = serviceName;
    this.model = model;
  }

  /**
   * The SQL without the formatting of the chat answer.
   */
  public String getSql()
  {
    return sql;
  }

  /**
   * The complete answer, exactly as the AI sent it.
   */
  public String getAnswer()
  {
    return answer;
  }

  /**
   * The name of the service that wrote the SQL, e.g. "Claude (Anthropic)".
   */
  public String getServiceName()
  {
    return serviceName;
  }

  public String getModel()
  {
    return model;
  }

  /**
   * Checks if there is a statement. If the AI could not do what was asked, it only writes a comment.
   */
  public boolean hasStatement()
  {
    return SqlSafety.hasStatement(sql);
  }

  /**
   * Checks if the SQL changes data or the structure of the database (the user gets a warning then).
   */
  public boolean changesData()
  {
    return SqlSafety.changesData(sql);
  }

  /**
   * If the AI only wrote comments (it could not do what was asked), this is the text of the comments.
   */
  public String getCommentText()
  {
    StringBuilder result = new StringBuilder();
    for (String line : sql.split("\\r?\\n"))
    {
      String text = line.trim();
      while (text.startsWith("-") || text.startsWith("/") || text.startsWith("*"))
      {
        text = text.substring(1);
      }
      text = text.trim();
      if (text.endsWith("*/")) text = text.substring(0, text.length() - 2).trim();
      if (text.isEmpty()) continue;
      if (result.length() > 0) result.append(' ');
      result.append(text);
    }
    return result.toString();
  }

  /**
   * The SQL as it is put into the editor: two comment lines (what was asked, which AI wrote it),
   * a warning if the statement changes something, then the statement itself, ending with a semicolon.
   *
   * @param request        what the user asked for
   * @param commentPrefix  the text in front of the request, e.g. "AI assistant"
   * @param warning        the warning for statements that change data, may be null
   */
  public String toEditorText(String request, String commentPrefix, String warning)
  {
    StringBuilder result = new StringBuilder();
    result.append("-- ").append(commentPrefix).append(" (").append(serviceName);
    if (StringUtil.isNotBlank(model)) result.append(", ").append(model);
    result.append("): ").append(oneLine(request, 200)).append('\n');
    if (warning != null && changesData())
    {
      result.append("-- ").append(warning).append('\n');
    }
    result.append(withSemicolon(withoutEmptyLines(sql)));
    result.append('\n');
    return result.toString();
  }

  /**
   * Puts the text of the request in one line, so that it can be a comment.
   */
  static String oneLine(String text, int maxLength)
  {
    if (text == null) return "";
    String result = text.replaceAll("\\s+", " ").trim();
    if (result.length() > maxLength)
    {
      result = result.substring(0, maxLength - 3).trim() + "...";
    }
    return result;
  }

  /**
   * Removes the empty lines. If the user has set up that an empty line ends a statement, an empty line
   * in the middle of the statement would split it into pieces that can not be run.
   */
  static String withoutEmptyLines(String statement)
  {
    StringBuilder result = new StringBuilder(statement.length());
    for (String line : statement.split("\\r?\\n"))
    {
      if (line.trim().isEmpty()) continue;
      if (result.length() > 0) result.append('\n');
      result.append(line);
    }
    return result.toString();
  }

  /**
   * Makes sure the last statement ends with a semicolon, so that it can be run directly from the editor.
   */
  static String withSemicolon(String statement)
  {
    String result = statement.trim();
    if (result.isEmpty() || result.endsWith(";")) return result;

    // if the last line is a comment, the semicolon would become part of the comment
    int lastLineStart = result.lastIndexOf('\n') + 1;
    String lastLine = result.substring(lastLineStart).trim();
    if (lastLine.startsWith("--")) return result;
    return result + ";";
  }
}
