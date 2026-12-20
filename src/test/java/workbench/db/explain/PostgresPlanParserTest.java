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

public class PostgresPlanParserTest
{
  private static final String ANALYZED_PLAN =
    "[\n" +
    "  {\n" +
    "    \"Plan\": {\n" +
    "      \"Node Type\": \"Hash Join\",\n" +
    "      \"Parallel Aware\": false,\n" +
    "      \"Join Type\": \"Left\",\n" +
    "      \"Startup Cost\": 10.5,\n" +
    "      \"Total Cost\": 100.0,\n" +
    "      \"Plan Rows\": 200,\n" +
    "      \"Plan Width\": 64,\n" +
    "      \"Actual Startup Time\": 0.5,\n" +
    "      \"Actual Total Time\": 20.0,\n" +
    "      \"Actual Rows\": 180,\n" +
    "      \"Actual Loops\": 1,\n" +
    "      \"Hash Cond\": \"(o.customer_id = c.id)\",\n" +
    "      \"Plans\": [\n" +
    "        {\n" +
    "          \"Node Type\": \"Seq Scan\",\n" +
    "          \"Parent Relationship\": \"Outer\",\n" +
    "          \"Relation Name\": \"orders\",\n" +
    "          \"Alias\": \"o\",\n" +
    "          \"Startup Cost\": 0.0,\n" +
    "          \"Total Cost\": 70.0,\n" +
    "          \"Plan Rows\": 200,\n" +
    "          \"Plan Width\": 32,\n" +
    "          \"Actual Startup Time\": 0.01,\n" +
    "          \"Actual Total Time\": 15.0,\n" +
    "          \"Actual Rows\": 200,\n" +
    "          \"Actual Loops\": 1,\n" +
    "          \"Filter\": \"(status = 'open'::text)\",\n" +
    "          \"Rows Removed by Filter\": 10\n" +
    "        },\n" +
    "        {\n" +
    "          \"Node Type\": \"Hash\",\n" +
    "          \"Parent Relationship\": \"Inner\",\n" +
    "          \"Startup Cost\": 8.0,\n" +
    "          \"Total Cost\": 8.0,\n" +
    "          \"Plan Rows\": 50,\n" +
    "          \"Plan Width\": 32,\n" +
    "          \"Actual Startup Time\": 1.0,\n" +
    "          \"Actual Total Time\": 1.0,\n" +
    "          \"Actual Rows\": 50,\n" +
    "          \"Actual Loops\": 1,\n" +
    "          \"Plans\": [\n" +
    "            {\n" +
    "              \"Node Type\": \"Index Scan\",\n" +
    "              \"Parent Relationship\": \"Outer\",\n" +
    "              \"Index Name\": \"customer_pkey\",\n" +
    "              \"Relation Name\": \"customer\",\n" +
    "              \"Alias\": \"c\",\n" +
    "              \"Startup Cost\": 0.15,\n" +
    "              \"Total Cost\": 7.0,\n" +
    "              \"Plan Rows\": 50,\n" +
    "              \"Plan Width\": 32,\n" +
    "              \"Actual Startup Time\": 0.02,\n" +
    "              \"Actual Total Time\": 0.4,\n" +
    "              \"Actual Rows\": 50,\n" +
    "              \"Actual Loops\": 2,\n" +
    "              \"Output\": [\"id\", \"name\"],\n" +
    "              \"Workers\": [ {\"Worker Number\": 0} ]\n" +
    "            }\n" +
    "          ]\n" +
    "        }\n" +
    "      ]\n" +
    "    },\n" +
    "    \"Planning Time\": 0.3,\n" +
    "    \"Triggers\": [],\n" +
    "    \"Execution Time\": 20.5\n" +
    "  }\n" +
    "]";

  private static final String ESTIMATED_PLAN =
    "[{\"Plan\": {\"Node Type\": \"Nested Loop\", \"Startup Cost\": 0.0, \"Total Cost\": 50.0, \"Plan Rows\": 10, \"Plan Width\": 8, " +
    "\"Plans\": [" +
    "{\"Node Type\": \"Seq Scan\", \"Relation Name\": \"a\", \"Alias\": \"a\", \"Startup Cost\": 0.0, \"Total Cost\": 10.0, \"Plan Rows\": 5, \"Plan Width\": 4}, " +
    "{\"Node Type\": \"Seq Scan\", \"Relation Name\": \"b\", \"Alias\": \"bb\", \"Startup Cost\": 0.0, \"Total Cost\": 30.0, \"Plan Rows\": 5, \"Plan Width\": 4}" +
    "]}}]";

  @Test
  public void testAnalyzedPlan()
  {
    ExplainPlan plan = PostgresPlanParser.parse(ANALYZED_PLAN);
    assertTrue(plan.hasActualValues());
    assertEquals(0.3, plan.getPlanningTime(), 0.0001);
    assertEquals(20.5, plan.getExecutionTime(), 0.0001);
    assertEquals(ANALYZED_PLAN, plan.getRawPlan());

    PlanNode root = plan.getRoot();
    assertEquals("Hash Join", root.getNodeType());
    assertEquals("Hash Join (Left)", root.getDescription());
    assertEquals(100.0, root.getTotalCost(), 0.0001);
    assertEquals("(o.customer_id = c.id)", root.getString("Hash Cond"));
    assertNull(root.getParent());
    assertEquals(2, root.getChildren().size());

    List<PlanNode> all = plan.getAllNodes();
    assertEquals(4, all.size());
    assertEquals("Hash Join (Left)", all.get(0).getDescription());

    PlanNode seq = root.getChildren().get(0);
    assertEquals("Seq Scan on orders o", seq.getDescription());
    assertEquals("(status = 'open'::text)", seq.getString("Filter"));
    assertEquals(10L, seq.getProperty("Rows Removed by Filter"));
    assertSame(root, seq.getParent());

    PlanNode hash = root.getChildren().get(1);
    assertEquals("Hash", hash.getDescription());

    PlanNode index = hash.getChildren().get(0);
    assertEquals("Index Scan using customer_pkey on customer c", index.getDescription());
    // lists of simple values are displayed as a comma separated text, structures are ignored
    assertEquals("id, name", index.getString("Output"));
    assertFalse(index.getProperties().containsKey("Workers"));
    assertFalse(index.getProperties().containsKey("Plans"));
  }

  @Test
  public void testOwnValuesAndShares()
  {
    ExplainPlan plan = PostgresPlanParser.parse(ANALYZED_PLAN);
    PlanNode root = plan.getRoot();
    PlanNode seq = root.getChildren().get(0);
    PlanNode hash = root.getChildren().get(1);
    PlanNode index = hash.getChildren().get(0);

    // 100 - 70 - 8
    assertEquals(22.0, root.getOwnCost(), 0.0001);
    assertEquals(70.0, seq.getOwnCost(), 0.0001);
    assertEquals(1.0, hash.getOwnCost(), 0.0001);

    // 20 - 15 - 1
    assertEquals(4.0, root.getOwnTime(), 0.0001);
    assertEquals(15.0, seq.getOwnTime(), 0.0001);
    // the time is reported per loop: 0.4 * 2
    assertEquals(0.8, index.getTotalTime(), 0.0001);
    assertEquals(0.2, hash.getOwnTime(), 0.0001);

    // the time is used because the statement was executed
    assertEquals(0.75, plan.getShare(seq), 0.0001);
    assertEquals(0.2, plan.getShare(root), 0.0001);
    assertSame(seq, plan.getMostExpensiveNode());
  }

  @Test
  public void testEstimatedPlan()
  {
    ExplainPlan plan = PostgresPlanParser.parse(ESTIMATED_PLAN);
    assertFalse(plan.hasActualValues());
    assertNull(plan.getPlanningTime());
    assertNull(plan.getExecutionTime());

    PlanNode root = plan.getRoot();
    assertNull(root.getOwnTime());
    assertEquals(10.0, root.getOwnCost(), 0.0001);

    PlanNode b = root.getChildren().get(1);
    assertEquals("Seq Scan on b bb", b.getDescription());
    assertEquals(0.6, plan.getShare(b), 0.0001);
    assertSame(b, plan.getMostExpensiveNode());
  }

  @Test
  public void testSingleObjectWithoutArray()
  {
    ExplainPlan plan = PostgresPlanParser.parse("{\"Plan\": {\"Node Type\": \"Result\", \"Total Cost\": 0.01}}");
    assertEquals("Result", plan.getRoot().getNodeType());
    assertSame(plan.getRoot(), plan.getMostExpensiveNode());
  }

  @Test
  public void testInvalidPlans()
  {
    assertThrows(IllegalArgumentException.class, () -> PostgresPlanParser.parse("[]"));
    assertThrows(IllegalArgumentException.class, () -> PostgresPlanParser.parse("{\"foo\": 1}"));
    assertThrows(IllegalArgumentException.class, () -> PostgresPlanParser.parse("[{\"Plan\": 1}]"));
    assertThrows(IllegalArgumentException.class, () -> PostgresPlanParser.parse("this is not json"));
    assertThrows(IllegalArgumentException.class, () -> PostgresPlanParser.parse("42"));
  }
}
