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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class InformixPlanParserTest
{
  private static final String JOIN_PLAN =
    "QUERY: (OPTIMIZATION TIMESTAMP: 12-21-2026 04:00:00)\n" +
    "------\n" +
    "select c.fname, o.order_num from customer c, orders o where c.customer_num = o.customer_num and c.customer_num = 101\n" +
    "\n" +
    "Estimated Cost: 4\n" +
    "Estimated # of Rows Returned: 2\n" +
    "\n" +
    "  1) informix.c: INDEX PATH\n" +
    "\n" +
    "    (1) Index Name: informix. 100_1\n" +
    "        Index Keys: customer_num   (Serial, fragments: ALL)\n" +
    "        Lower Index Filter: informix.c.customer_num = 101\n" +
    "\n" +
    "  2) informix.o: SEQUENTIAL SCAN\n" +
    "\n" +
    "        Filters: informix.o.customer_num = 101\n" +
    "NESTED LOOP JOIN\n";

  @Test
  public void testJoinPlan()
  {
    ExplainPlan plan = InformixPlanParser.parse(JOIN_PLAN, null, null);
    PlanNode root = plan.getRoot();
    assertEquals(InformixPlanParser.NODE_QUERY, root.getNodeType());
    assertEquals(4.0, root.getTotalCost());
    assertEquals(2.0, root.getPlanRows());
    assertEquals(JOIN_PLAN, plan.getRawPlan());

    List<PlanNode> tables = root.getChildren();
    assertEquals(2, tables.size());

    PlanNode customer = tables.get(0);
    assertEquals("INDEX PATH", customer.getNodeType());
    assertEquals("informix.c", customer.getString(PlanNode.PROP_RELATION));
    assertEquals("informix. 100_1", customer.getString(PlanNode.PROP_INDEX));
    assertEquals("informix.c.customer_num = 101", customer.getString(InformixPlanParser.PROP_LOWER_FILTER));
    assertNull(customer.getProperty(InformixPlanParser.PROP_FULL_SCAN));

    PlanNode orders = tables.get(1);
    assertEquals("SEQUENTIAL SCAN", orders.getNodeType());
    assertEquals(Boolean.TRUE, orders.getProperty(InformixPlanParser.PROP_FULL_SCAN));
    assertEquals("informix.o.customer_num = 101", orders.getString(InformixPlanParser.PROP_FILTER));
    assertEquals("NESTED LOOP JOIN", orders.getString(PlanNode.PROP_JOIN_TYPE));
    assertTrue(orders.getDescription().contains("informix.o"));
  }

  @Test
  public void testSubquery()
  {
    String text =
      "Estimated Cost: 10\n" +
      "Estimated # of Rows Returned: 5\n" +
      "Temporary Files Required For: Order By\n" +
      "\n" +
      "  1) informix.orders: SEQUENTIAL SCAN\n" +
      "\n" +
      "        Filters: informix.orders.customer_num = ANY <subquery>\n" +
      "\n" +
      "    Subquery:\n" +
      "    ---------\n" +
      "    Estimated Cost: 2\n" +
      "    Estimated # of Rows Returned: 1\n" +
      "\n" +
      "      1) informix.customer: INDEX PATH\n" +
      "\n" +
      "        (1) Index Name: informix.cust_ix\n";
    ExplainPlan plan = InformixPlanParser.parse(text, null, null);
    PlanNode root = plan.getRoot();
    assertEquals(10.0, root.getTotalCost());
    assertEquals("Order By", root.getString(InformixPlanParser.PROP_TEMP_FILES));
    assertEquals(2, root.getChildren().size());

    PlanNode sub = root.getChildren().get(1);
    assertEquals(InformixPlanParser.NODE_SUBQUERY, sub.getNodeType());
    assertEquals(2.0, sub.getTotalCost());
    assertEquals(1, sub.getChildren().size());
    assertEquals("informix.cust_ix", sub.getChildren().get(0).getString(PlanNode.PROP_INDEX));
  }

  @Test
  public void testFallbackValues()
  {
    ExplainPlan plan = InformixPlanParser.parse("  1) informix.t: SEQUENTIAL SCAN\n", 12.0, 1000.0);
    assertEquals(12.0, plan.getRoot().getTotalCost());
    assertEquals(1000.0, plan.getRoot().getPlanRows());
  }

  @Test
  public void testEmpty()
  {
    assertThrows(IllegalArgumentException.class, () -> InformixPlanParser.parse("  ", null, null));
  }

  @Test
  public void testFindPlanRow()
  {
    List<ExplainRunner.InformixPlanRow> rows = List.of(
      new ExplainRunner.InformixPlanRow("SET EXPLAIN ON AVOID_EXECUTE", "x", null, null),
      new ExplainRunner.InformixPlanRow("select * from orders", "plan orders", 3.0, 10.0),
      new ExplainRunner.InformixPlanRow("select *\nfrom   customer", "plan customer", 1.0, 1.0),
      new ExplainRunner.InformixPlanRow("SELECT ... FROM sysmaster:syssqexplain", "own", null, null));

    assertEquals("plan customer", ExplainRunner.findInformixPlan(rows, "SELECT * FROM customer;").plan);
    assertEquals("plan orders", ExplainRunner.findInformixPlan(rows, "select * from orders").plan);
    // no exact match: the last real statement
    assertEquals("plan customer", ExplainRunner.findInformixPlan(rows, "select 1 from dual").plan);
    assertNull(ExplainRunner.findInformixPlan(List.of(), "select 1"));
  }
}
