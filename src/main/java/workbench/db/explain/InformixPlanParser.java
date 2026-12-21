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
package workbench.db.explain;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import workbench.util.StringUtil;

/**
 * Converts the text of an Informix query plan (the format of SET EXPLAIN / sqexplain.out)
 * into an {@link ExplainPlan}.
 *
 * <p>Informix only reports the estimated cost and rows for the whole statement, not for the
 * single steps. Each table that is accessed becomes a child of the root node, with the access
 * method as the node type (e.g. "SEQUENTIAL SCAN" or "INDEX PATH").</p>
 *
 * Example of the input:
 * <pre>
 * Estimated Cost: 3
 * Estimated # of Rows Returned: 1
 *
 *   1) informix.customer: INDEX PATH
 *
 *     (1) Index Name: informix.100_1
 *         Index Keys: customer_num   (Serial, fragments: ALL)
 *         Lower Index Filter: informix.customer.customer_num = 101
 *
 *   2) informix.orders: SEQUENTIAL SCAN
 *
 *         Filters: informix.orders.customer_num = 101
 * NESTED LOOP JOIN
 * </pre>
 */
public class InformixPlanParser
{
  public static final String NODE_QUERY = "Query";
  public static final String NODE_SUBQUERY = "Subquery";
  public static final String PROP_FILTER = "Filters";
  public static final String PROP_INDEX_KEYS = "Index Keys";
  public static final String PROP_LOWER_FILTER = "Lower Index Filter";
  public static final String PROP_UPPER_FILTER = "Upper Index Filter";
  public static final String PROP_TEMP_FILES = "Temporary Files Required For";
  public static final String PROP_FULL_SCAN = "Full Table Scan";
  public static final String SEQUENTIAL_SCAN = "SEQUENTIAL SCAN";

  private static final Pattern COST = Pattern.compile("^\\s*Estimated Cost:\\s*([0-9.,]+)", Pattern.CASE_INSENSITIVE);
  private static final Pattern ROWS = Pattern.compile("^\\s*Estimated # of Rows Returned:\\s*([0-9.,]+)", Pattern.CASE_INSENSITIVE);
  private static final Pattern TABLE = Pattern.compile("^\\s*(\\d+)\\)\\s+(\\S+?)\\s*:\\s+(.+?)\\s*$");
  private static final Pattern JOIN = Pattern.compile("^\\s*((?:NESTED LOOP|DYNAMIC HASH|SORT MERGE|MERGE)\\s+JOIN.*?)\\s*$", Pattern.CASE_INSENSITIVE);
  private static final Pattern INDEX_NAME = Pattern.compile("^\\s*(?:\\(\\d+\\)\\s*)?Index Name:\\s*(.+?)\\s*$", Pattern.CASE_INSENSITIVE);
  private static final Pattern KEY_VALUE = Pattern.compile("^\\s*(Filters|Index Keys|Lower Index Filter|Upper Index Filter|Temporary Files Required For):\\s*(.*?)\\s*$", Pattern.CASE_INSENSITIVE);
  private static final Pattern SUBQUERY = Pattern.compile("^\\s*Subquery:\\s*$", Pattern.CASE_INSENSITIVE);

  private InformixPlanParser()
  {
  }

  /**
   * Parse the plan text.
   *
   * @param planText  the plan as written by SET EXPLAIN
   * @param estCost   the estimated cost if known from another source (used if the text does not contain it)
   * @param estRows   the estimated rows if known from another source (used if the text does not contain it)
   * @return the plan, never null
   * @throws IllegalArgumentException if the text is empty
   */
  public static ExplainPlan parse(String planText, Double estCost, Double estRows)
  {
    if (StringUtil.isBlank(planText))
    {
      throw new IllegalArgumentException("The execution plan is empty");
    }

    PlanNode root = new PlanNode(NODE_QUERY);
    PlanNode currentGroup = root;
    PlanNode currentTable = null;
    String lastKey = null;
    boolean costFound = false;
    boolean rowsFound = false;

    for (String line : planText.split("\\r?\\n"))
    {
      Matcher m;
      if ((m = COST.matcher(line)).find())
      {
        Double cost = toNumber(m.group(1));
        if (!costFound)
        {
          root.setProperty(PlanNode.PROP_TOTAL_COST, cost);
          costFound = true;
        }
        else if (currentGroup != root)
        {
          currentGroup.setProperty(PlanNode.PROP_TOTAL_COST, cost);
        }
        lastKey = null;
      }
      else if ((m = ROWS.matcher(line)).find())
      {
        Double rows = toNumber(m.group(1));
        if (!rowsFound)
        {
          root.setProperty(PlanNode.PROP_PLAN_ROWS, rows);
          rowsFound = true;
        }
        else if (currentGroup != root)
        {
          currentGroup.setProperty(PlanNode.PROP_PLAN_ROWS, rows);
        }
        lastKey = null;
      }
      else if (SUBQUERY.matcher(line).find())
      {
        PlanNode sub = new PlanNode(NODE_SUBQUERY);
        root.addChild(sub);
        currentGroup = sub;
        currentTable = null;
        lastKey = null;
      }
      else if ((m = TABLE.matcher(line)).find())
      {
        String access = m.group(3).toUpperCase(Locale.ROOT);
        currentTable = new PlanNode(access);
        currentTable.setProperty(PlanNode.PROP_RELATION, m.group(2));
        if (access.startsWith(SEQUENTIAL_SCAN))
        {
          currentTable.setProperty(PROP_FULL_SCAN, Boolean.TRUE);
        }
        currentGroup.addChild(currentTable);
        lastKey = null;
      }
      else if ((m = JOIN.matcher(line)).find())
      {
        // the join line follows the table that is joined to the previous ones
        if (currentTable != null)
        {
          currentTable.setProperty(PlanNode.PROP_JOIN_TYPE, m.group(1).trim());
        }
        lastKey = null;
      }
      else if ((m = INDEX_NAME.matcher(line)).find())
      {
        if (currentTable != null)
        {
          currentTable.setProperty(PlanNode.PROP_INDEX, m.group(1));
        }
        lastKey = null;
      }
      else if ((m = KEY_VALUE.matcher(line)).find())
      {
        String key = normalizeKey(m.group(1));
        PlanNode target = key.equals(PROP_TEMP_FILES) ? currentGroup : currentTable;
        if (target != null)
        {
          target.setProperty(key, m.group(2));
          lastKey = key;
        }
      }
      else if (lastKey != null && currentTable != null && line.startsWith("        ") && StringUtil.isNotBlank(line))
      {
        // continuation of a long filter expression
        Object value = currentTable.getProperty(lastKey);
        if (value != null)
        {
          currentTable.setProperty(lastKey, value + " " + line.trim());
        }
      }
      else if (StringUtil.isBlank(line))
      {
        lastKey = null;
      }
    }

    if (!costFound && estCost != null)
    {
      root.setProperty(PlanNode.PROP_TOTAL_COST, estCost);
    }
    if (!rowsFound && estRows != null)
    {
      root.setProperty(PlanNode.PROP_PLAN_ROWS, estRows);
    }
    return new ExplainPlan(root, null, null, planText);
  }

  private static String normalizeKey(String key)
  {
    for (String known : new String[] {PROP_FILTER, PROP_INDEX_KEYS, PROP_LOWER_FILTER, PROP_UPPER_FILTER, PROP_TEMP_FILES})
    {
      if (known.equalsIgnoreCase(key)) return known;
    }
    return key;
  }

  static Double toNumber(String value)
  {
    if (value == null) return null;
    try
    {
      return Double.valueOf(value.replace(",", ""));
    }
    catch (NumberFormatException e)
    {
      return null;
    }
  }
}
