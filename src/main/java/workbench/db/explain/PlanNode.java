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

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A single step (node) in an execution plan.
 *
 * The properties are stored with the names that the database uses (e.g. "Node Type", "Total Cost"),
 * so that everything the server reports can be displayed, even properties that are not known to this class.
 *
 * @see ExplainPlan
 */
public class PlanNode
{
  public static final String PROP_NODE_TYPE = "Node Type";
  public static final String PROP_RELATION = "Relation Name";
  public static final String PROP_ALIAS = "Alias";
  public static final String PROP_INDEX = "Index Name";
  public static final String PROP_CTE = "CTE Name";
  public static final String PROP_FUNCTION = "Function Name";
  public static final String PROP_JOIN_TYPE = "Join Type";
  public static final String PROP_STARTUP_COST = "Startup Cost";
  public static final String PROP_TOTAL_COST = "Total Cost";
  public static final String PROP_PLAN_ROWS = "Plan Rows";
  public static final String PROP_PLAN_WIDTH = "Plan Width";
  public static final String PROP_ACTUAL_STARTUP_TIME = "Actual Startup Time";
  public static final String PROP_ACTUAL_TOTAL_TIME = "Actual Total Time";
  public static final String PROP_ACTUAL_ROWS = "Actual Rows";
  public static final String PROP_ACTUAL_LOOPS = "Actual Loops";

  private final Map<String, Object> properties = new LinkedHashMap<>();
  private final List<PlanNode> children = new ArrayList<>();
  private PlanNode parent;

  public PlanNode(String nodeType)
  {
    properties.put(PROP_NODE_TYPE, nodeType == null ? "?" : nodeType);
  }

  public void setProperty(String name, Object value)
  {
    properties.put(name, value);
  }

  public Object getProperty(String name)
  {
    return properties.get(name);
  }

  /**
   * The properties of this node in the order they were reported by the database.
   */
  public Map<String, Object> getProperties()
  {
    return Collections.unmodifiableMap(properties);
  }

  public void addChild(PlanNode child)
  {
    child.parent = this;
    children.add(child);
  }

  public List<PlanNode> getChildren()
  {
    return Collections.unmodifiableList(children);
  }

  public PlanNode getParent()
  {
    return parent;
  }

  public String getNodeType()
  {
    return getString(PROP_NODE_TYPE);
  }

  public String getString(String name)
  {
    Object value = properties.get(name);
    return value == null ? null : value.toString();
  }

  public Double getNumber(String name)
  {
    Object value = properties.get(name);
    if (value instanceof Number n)
    {
      return n.doubleValue();
    }
    return null;
  }

  public Double getStartupCost()
  {
    return getNumber(PROP_STARTUP_COST);
  }

  public Double getTotalCost()
  {
    return getNumber(PROP_TOTAL_COST);
  }

  public Double getPlanRows()
  {
    return getNumber(PROP_PLAN_ROWS);
  }

  public Double getActualRows()
  {
    return getNumber(PROP_ACTUAL_ROWS);
  }

  public Double getActualLoops()
  {
    return getNumber(PROP_ACTUAL_LOOPS);
  }

  /**
   * Returns true if the plan was executed (EXPLAIN ANALYZE) and the real times are available.
   */
  public boolean hasActualValues()
  {
    return getNumber(PROP_ACTUAL_TOTAL_TIME) != null;
  }

  /**
   * The total time (in milliseconds) that was spent in this node including its children.
   *
   * The database reports the time for a single execution of a node, so this is multiplied
   * with the number of loops.
   *
   * @return the time or null if the plan was not executed
   */
  public Double getTotalTime()
  {
    Double time = getNumber(PROP_ACTUAL_TOTAL_TIME);
    if (time == null) return null;
    Double loops = getActualLoops();
    return loops == null ? time : time * loops;
  }

  /**
   * The cost that is caused by this node alone (without the cost of its children).
   *
   * @return the cost or null if the database did not report a cost
   */
  public Double getOwnCost()
  {
    Double total = getTotalCost();
    if (total == null) return null;
    double own = total;
    for (PlanNode child : children)
    {
      Double childCost = child.getTotalCost();
      if (childCost != null) own -= childCost;
    }
    return Math.max(0.0, own);
  }

  /**
   * The time (in milliseconds) that was spent in this node alone (without the time of its children).
   *
   * @return the time or null if the plan was not executed
   */
  public Double getOwnTime()
  {
    Double total = getTotalTime();
    if (total == null) return null;
    double own = total;
    for (PlanNode child : children)
    {
      Double childTime = child.getTotalTime();
      if (childTime != null) own -= childTime;
    }
    return Math.max(0.0, own);
  }

  /**
   * A short, readable description of the node, e.g. "Index Scan using person_pkey on person p".
   */
  public String getDescription()
  {
    StringBuilder result = new StringBuilder(getNodeType());

    String joinType = getString(PROP_JOIN_TYPE);
    if (joinType != null && !joinType.equalsIgnoreCase("Inner"))
    {
      result.append(" (").append(joinType).append(')');
    }

    String index = getString(PROP_INDEX);
    if (index != null)
    {
      result.append(" using ").append(index);
    }

    String object = getString(PROP_RELATION);
    if (object == null) object = getString(PROP_CTE);
    if (object == null) object = getString(PROP_FUNCTION);
    if (object != null)
    {
      result.append(" on ").append(object);
      String alias = getString(PROP_ALIAS);
      if (alias != null && !alias.equals(object))
      {
        result.append(' ').append(alias);
      }
    }
    return result.toString();
  }

  @Override
  public String toString()
  {
    return getDescription();
  }
}
