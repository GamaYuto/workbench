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

import java.util.List;
import java.util.Map;

import workbench.util.SimpleJsonParser;

/**
 * Converts the output of <tt>EXPLAIN (FORMAT JSON)</tt> of PostgreSQL into an {@link ExplainPlan}.
 *
 */
public class PostgresPlanParser
{
  private static final String KEY_PLAN = "Plan";
  private static final String KEY_CHILDREN = "Plans";
  private static final String KEY_PLANNING_TIME = "Planning Time";
  private static final String KEY_EXECUTION_TIME = "Execution Time";

  private PostgresPlanParser()
  {
  }

  /**
   * Parse the JSON document returned by <tt>EXPLAIN (FORMAT JSON)</tt>
   *
   * @param json the document
   * @return the plan, never null
   * @throws IllegalArgumentException if the text is not a valid execution plan
   */
  public static ExplainPlan parse(String json)
  {
    Object doc = SimpleJsonParser.parse(json);

    // PostgreSQL returns an array with exactly one element
    if (doc instanceof List<?> list)
    {
      if (list.isEmpty())
      {
        throw new IllegalArgumentException("The execution plan is empty");
      }
      doc = list.get(0);
    }

    if (!(doc instanceof Map<?, ?> top) || !(top.get(KEY_PLAN) instanceof Map<?, ?> planMap))
    {
      throw new IllegalArgumentException("The text is not an execution plan");
    }

    PlanNode root = createNode(planMap, 0);
    Double planning = toNumber(top.get(KEY_PLANNING_TIME));
    Double execution = toNumber(top.get(KEY_EXECUTION_TIME));
    return new ExplainPlan(root, planning, execution, json);
  }

  private static PlanNode createNode(Map<?, ?> map, int depth)
  {
    if (depth > 200)
    {
      throw new IllegalArgumentException("The execution plan is nested too deeply");
    }

    Object type = map.get(PlanNode.PROP_NODE_TYPE);
    PlanNode node = new PlanNode(type == null ? null : type.toString());

    for (Map.Entry<?, ?> entry : map.entrySet())
    {
      String name = String.valueOf(entry.getKey());
      Object value = entry.getValue();

      if (name.equals(PlanNode.PROP_NODE_TYPE))
      {
        continue;
      }

      if (name.equals(KEY_CHILDREN))
      {
        if (value instanceof List<?> children)
        {
          for (Object child : children)
          {
            if (child instanceof Map<?, ?> childMap)
            {
              node.addChild(createNode(childMap, depth + 1));
            }
          }
        }
      }
      else if (value instanceof List<?> list)
      {
        // e.g. "Output" or "Sort Key": a list of simple values is displayed as a comma separated list
        String text = joinSimpleValues(list);
        if (text != null)
        {
          node.setProperty(name, text);
        }
      }
      else if (!(value instanceof Map))
      {
        node.setProperty(name, value);
      }
    }
    return node;
  }

  private static String joinSimpleValues(List<?> list)
  {
    StringBuilder result = new StringBuilder();
    for (Object item : list)
    {
      if (item instanceof Map || item instanceof List)
      {
        // Structures like "Workers" are not displayed
        return null;
      }
      if (result.length() > 0) result.append(", ");
      result.append(item);
    }
    return result.toString();
  }

  private static Double toNumber(Object value)
  {
    return value instanceof Number n ? n.doubleValue() : null;
  }
}
