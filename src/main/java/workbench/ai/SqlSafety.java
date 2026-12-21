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

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import workbench.util.StringUtil;

/**
 * Looks at the SQL that was written by the AI, to warn the user about statements that change something.
 * <br/>
 * The SQL is never executed by the assistant, this check only decides if a warning is shown.
 * It is deliberately careful: everything that is not clearly a query counts as "changes something".
 */
public class SqlSafety
{
  private static final Set<String> QUERY_VERBS = Set.of("SELECT", "VALUES", "SHOW", "DESCRIBE", "DESC", "EXPLAIN", "TABLE", "SET", "USE");
  private static final Set<String> WRITING_WORDS = Set.of("INSERT", "UPDATE", "DELETE", "MERGE", "TRUNCATE", "DROP", "ALTER", "CREATE");

  private static final Pattern BLOCK_COMMENT = Pattern.compile("/\\*.*?(\\*/|$)", Pattern.DOTALL);
  private static final Pattern LINE_COMMENT = Pattern.compile("--[^\\r\\n]*");
  private static final Pattern DOLLAR_QUOTE = Pattern.compile("\\$([A-Za-z_]*)\\$.*?\\$\\1\\$", Pattern.DOTALL);
  private static final Pattern STRING_LITERAL = Pattern.compile("'(?:[^']|'')*('|$)");
  private static final Pattern QUOTED_NAME = Pattern.compile("\"[^\"]*(\"|$)");
  private static final Pattern WORD = Pattern.compile("[A-Za-z_][A-Za-z0-9_$]*");

  private SqlSafety()
  {
  }

  /**
   * Removes comments, texts in quotes and quoted names, so that only the SQL words are left.
   */
  static String strip(String sql)
  {
    if (sql == null) return "";
    String result = BLOCK_COMMENT.matcher(sql).replaceAll(" ");
    result = DOLLAR_QUOTE.matcher(result).replaceAll(" ");
    result = STRING_LITERAL.matcher(result).replaceAll(" ");
    result = QUOTED_NAME.matcher(result).replaceAll(" ");
    result = LINE_COMMENT.matcher(result).replaceAll(" ");
    return result;
  }

  /**
   * Checks if there is at least one statement, i.e. something that is not only comments.
   */
  public static boolean hasStatement(String sql)
  {
    return StringUtil.isNotBlank(strip(sql).replace(';', ' '));
  }

  /**
   * Checks if one of the statements may change data or the structure of the database.
   *
   * @return true if at least one statement is not a plain query
   */
  public static boolean changesData(String sql)
  {
    String clean = strip(sql);
    for (String statement : clean.split(";"))
    {
      List<String> words = words(statement);
      if (words.isEmpty()) continue;
      String verb = words.get(0);

      if (QUERY_VERBS.contains(verb))
      {
        if ("SELECT".equals(verb) && words.contains("INTO")) return true; // creates a table (or a temporary table)
        if ("EXPLAIN".equals(verb) && containsWritingWord(words)) return true;
      }
      else if ("WITH".equals(verb))
      {
        if (containsWritingWord(words)) return true;
        if (words.contains("INTO")) return true;
      }
      else
      {
        return true;
      }
    }
    return false;
  }

  private static boolean containsWritingWord(List<String> words)
  {
    for (String word : words)
    {
      if (WRITING_WORDS.contains(word)) return true;
    }
    return false;
  }

  private static List<String> words(String statement)
  {
    List<String> result = new java.util.ArrayList<>();
    Matcher matcher = WORD.matcher(statement);
    while (matcher.find())
    {
      result.add(matcher.group().toUpperCase(Locale.ROOT));
    }
    return result;
  }
}
