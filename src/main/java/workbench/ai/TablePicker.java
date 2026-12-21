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

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * First step for a very large schema: the AI gets only the names of all tables and views, and says which of them
 * are needed for the request. Only for those tables the columns are read and sent in the second step.
 * <br/>
 * This is needed because in many databases the names of the tables are abbreviations that do not look like
 * the words of the request (e.g. <tt>pacientes</tt> is called <tt>hcpacien</tt>), so comparing words is not enough.
 * <br/>
 * Only names are sent in this step, never columns or data.
 */
public class TablePicker
{
  /** The most names that are sent. */
  public static final int MAX_NAMES = 6000;

  /** The most tables the AI may choose. */
  public static final int MAX_PICKED = 25;

  /** The most characters for the list of tables (with their columns). If it is longer, fewer columns are sent. */
  static final int MAX_LIST_CHARS = 90000;

  private static final int[] COLUMNS_PER_TABLE = { 12, 5 };
  private static final int MAX_CURRENT_SQL_LENGTH = 4000;

  static final String SYSTEM_PROMPT =
    "You help to find the tables that are needed to answer a SQL request. " +
    "You get the names of all tables and views of a database and a request. " +
    "Often the first columns of each table are listed after its name, they help to find out what the table contains " +
    "(for example a table with the columns of a patient and of an invoice links both). " +
    "The names of tables and columns are often abbreviations, mostly of Spanish words " +
    "(for example \"pac\" can mean patient, \"fac\" invoice, \"cli\" customer, \"med\" doctor or medicine).\n" +
    "\n" +
    "Answer with the names of the tables that are most likely needed to write the query, " +
    "including the tables that are needed to join them. " +
    "Write at most " + MAX_PICKED + " names, one per line, the most important first. " +
    "Copy the names exactly as they are written in the list. " +
    "Write only the names, without explanations. " +
    "If no table seems to be related to the request, answer with the single word NONE.";

  private TablePicker()
  {
  }

  /**
   * Creates the text for the first step.
   *
   * @param names       the names of all tables and views
   * @param request     what the user asked for
   * @param currentSql  the SQL that is already in the editor, may be null
   */
  public static AiPrompt buildPrompt(List<String> names, String request, String currentSql)
  {
    return buildPrompt(names, null, request, currentSql);
  }

  /**
   * Creates the text for the first step, with the first columns of every table.
   * <br/>
   * If the list gets too long, fewer columns are listed for every table, in the end only the names of the tables.
   *
   * @param names       the names of all tables and views
   * @param columns     the names of the columns by the name of the table (upper and lower case do not matter), may be null
   * @param request     what the user asked for
   * @param currentSql  the SQL that is already in the editor, may be null
   */
  public static AiPrompt buildPrompt(List<String> names, Map<String, List<String>> columns, String request, String currentSql)
  {
    StringBuilder user = new StringBuilder();
    int count = Math.min(names.size(), MAX_NAMES);
    List<String> listed = names.subList(0, count);

    String list = null;
    boolean withColumns = false;
    Map<String, List<String>> byLowerCase = lowerCaseKeys(columns);
    if (!byLowerCase.isEmpty())
    {
      for (int maxColumns : COLUMNS_PER_TABLE)
      {
        list = describe(listed, byLowerCase, maxColumns);
        withColumns = true;
        if (list.length() <= MAX_LIST_CHARS) break;
        list = null;
      }
    }
    if (list == null)
    {
      withColumns = false;
      list = String.join(", ", listed);
    }

    user.append("TABLES AND VIEWS (").append(names.size()).append(withColumns ? ", each followed by its first columns" : "").append("):\n");
    user.append(list);
    if (names.size() > count)
    {
      user.append("\n(").append(names.size() - count).append(" more names are not listed)");
    }
    user.append("\n\n");

    if (currentSql != null && !currentSql.isBlank())
    {
      String sql = currentSql.trim();
      if (sql.length() > MAX_CURRENT_SQL_LENGTH) sql = sql.substring(0, MAX_CURRENT_SQL_LENGTH);
      user.append("SQL THAT IS ALREADY IN THE EDITOR:\n").append(sql).append("\n\n");
    }
    user.append("REQUEST:\n").append(request == null ? "" : request.trim()).append('\n');
    return new AiPrompt(SYSTEM_PROMPT, user.toString());
  }

  private static Map<String, List<String>> lowerCaseKeys(Map<String, List<String>> columns)
  {
    Map<String, List<String>> result = new HashMap<>();
    if (columns == null) return result;
    for (Map.Entry<String, List<String>> entry : columns.entrySet())
    {
      result.putIfAbsent(entry.getKey().toLowerCase(Locale.ROOT), entry.getValue());
    }
    return result;
  }

  private static String describe(List<String> names, Map<String, List<String>> columns, int maxColumns)
  {
    StringBuilder result = new StringBuilder();
    for (String name : names)
    {
      if (result.length() > 0) result.append('\n');
      result.append(name);
      List<String> cols = columns.get(name.toLowerCase(Locale.ROOT));
      if (cols == null || cols.isEmpty()) continue;
      result.append(": ");
      for (int i = 0; i < cols.size() && i < maxColumns; i++)
      {
        if (i > 0) result.append(", ");
        result.append(cols.get(i));
      }
      if (cols.size() > maxColumns) result.append(", ...");
    }
    return result.toString();
  }

  /**
   * Reads the answer of the AI.
   * <br/>
   * Only names that really exist are returned, the AI sometimes adds a schema in front of a name
   * ("informix.factura"), bullets or quotes. Names are found independent of upper and lower case.
   *
   * @param answer  the text that was answered by the AI
   * @param names   the names of all tables and views
   * @return the existing names the AI chose, in the order of the answer (at most {@link #MAX_PICKED})
   */
  public static List<String> parse(String answer, Collection<String> names)
  {
    List<String> result = new ArrayList<>();
    if (answer == null || answer.isBlank()) return result;

    Map<String, String> byLowerCase = new HashMap<>();
    for (String name : names)
    {
      byLowerCase.putIfAbsent(name.toLowerCase(Locale.ROOT), name);
    }

    Set<String> found = new LinkedHashSet<>();
    for (String part : answer.split("[\\r\\n,;]+"))
    {
      String name = clean(part);
      if (name.isEmpty()) continue;

      String exact = byLowerCase.get(name.toLowerCase(Locale.ROOT));
      if (exact == null)
      {
        int dot = name.lastIndexOf('.');
        if (dot >= 0) exact = byLowerCase.get(name.substring(dot + 1).toLowerCase(Locale.ROOT));
      }
      if (exact != null) found.add(exact);
      if (found.size() >= MAX_PICKED) break;
    }
    result.addAll(found);
    return result;
  }

  private static String clean(String text)
  {
    String result = text.trim();
    // bullets and numbers in front of the name: "- name", "* name", "1. name", "1) name"
    result = result.replaceFirst("^(?:[-*\\u2022]+|\\d+[.)])\\s*", "");
    // quotes and code marks around the name
    result = result.replaceAll("^[`'\"\\[]+|[`'\"\\]]+$", "");
    return result.trim();
  }
}
