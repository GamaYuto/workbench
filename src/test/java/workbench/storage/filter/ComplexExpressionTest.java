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
package workbench.storage.filter;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ComplexExpressionTest
{
  @Test
  public void testOrExpression()
  {
    ComplexExpression expr = new OrExpression();
    expr.addColumnExpression("firstname", new ContainsComparator(), "pho", true);
    expr.addColumnExpression("lastname", new ContainsComparator(), "ble", true);

    Map<String, Object> values = new HashMap<>();
    values.put("firstname", "zaphod");
    values.put("lastname", "Beeblebrox");
    values.put("age", 43);
    values.put("spaceship", null);
    assertTrue(expr.evaluate(values));
  }

  @Test
  public void testAndExpression()
    throws Exception
  {
    ComplexExpression expr = new AndExpression();
    expr.addColumnExpression("firstname", new StringEqualsComparator(), "Zaphod");
    expr.addColumnExpression("lastname", new StartsWithComparator(), "Bee");
    expr.addColumnExpression("age", new GreaterOrEqualComparator(), 42);

    Map<String, Object> values = new HashMap<>();
    values.put("firstname", "zaphod");
    values.put("lastname", "Beeblebrox");
    values.put("age", 43);
    assertTrue(expr.evaluate(values));

    values.clear();
    values.put("firstname", "zaphod");
    values.put("lastname", "Beeblebrox");
    values.put("age", 40);
    assertFalse(expr.evaluate(values));

    values.clear();
    values.put("firstname", "zaphod");
    values.put("lastname", null);
    values.put("age", 40);

    expr = new AndExpression();
    expr.addColumnExpression("lastname", new IsNullComparator(), null);
    assertTrue(expr.evaluate(values));
  }

}
