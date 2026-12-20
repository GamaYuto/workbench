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
import java.util.List;

/**
 * An execution plan: a tree of {@link PlanNode}s plus the timing information for the whole statement.
 *
 * @see PostgresPlanParser
 */
public class ExplainPlan
{
  private final PlanNode root;
  private final Double planningTime;
  private final Double executionTime;
  private final String rawPlan;

  public ExplainPlan(PlanNode root, Double planningTime, Double executionTime, String rawPlan)
  {
    this.root = root;
    this.planningTime = planningTime;
    this.executionTime = executionTime;
    this.rawPlan = rawPlan;
  }

  public PlanNode getRoot()
  {
    return root;
  }

  /**
   * The time (in milliseconds) the database needed to create the plan.
   * Only available if the statement was executed.
   */
  public Double getPlanningTime()
  {
    return planningTime;
  }

  /**
   * The time (in milliseconds) the database needed to execute the statement.
   * Only available if the statement was executed.
   */
  public Double getExecutionTime()
  {
    return executionTime;
  }

  /**
   * The plan as it was returned by the database.
   */
  public String getRawPlan()
  {
    return rawPlan;
  }

  /**
   * True if the statement was executed (EXPLAIN ANALYZE) and the real times are available.
   */
  public boolean hasActualValues()
  {
    return root.hasActualValues();
  }

  /**
   * All nodes of the plan, the parent comes before its children.
   */
  public List<PlanNode> getAllNodes()
  {
    List<PlanNode> result = new ArrayList<>();
    collect(root, result);
    return result;
  }

  private void collect(PlanNode node, List<PlanNode> result)
  {
    result.add(node);
    for (PlanNode child : node.getChildren())
    {
      collect(child, result);
    }
  }

  /**
   * The share (0 to 1) of the total effort that is caused by the node alone.
   *
   * If the statement was executed, the time is used, otherwise the estimated cost.
   */
  public double getShare(PlanNode node)
  {
    Double own;
    Double total;
    if (hasActualValues())
    {
      own = node.getOwnTime();
      total = root.getTotalTime();
    }
    else
    {
      own = node.getOwnCost();
      total = root.getTotalCost();
    }
    if (own == null || total == null || total <= 0) return 0.0;
    return Math.min(1.0, own / total);
  }

  /**
   * Returns the node that is responsible for the biggest part of the effort (the most expensive step).
   */
  public PlanNode getMostExpensiveNode()
  {
    PlanNode result = root;
    double max = -1;
    for (PlanNode node : getAllNodes())
    {
      double share = getShare(node);
      if (share > max)
      {
        max = share;
        result = node;
      }
    }
    return result;
  }
}
