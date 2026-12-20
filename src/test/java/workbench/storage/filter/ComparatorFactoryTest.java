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

import java.util.Date;
import java.util.List;

import workbench.util.ClassFinder;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;


public class ComparatorFactoryTest
{

  public ComparatorFactoryTest()
  {
  }

  @Test
  public void testFactory()
    throws Exception
  {
    List<Class> classList = ClassFinder.getClasses("workbench.storage.filter");

    int count = 0;
    for (Class clz : classList)
    {
      if (!clz.isInterface() && ColumnComparator.class.isAssignableFrom(clz))
      {
        //System.out.println(clz.getName()  + " is a comparator");
        count ++;
      }
    }

    // Make sure all comparators are returned by the factory
    ComparatorFactory factory = new ComparatorFactory();
    List<ColumnComparator> comps = factory.getAvailableComparators();
    assertNotNull(comps);
    assertEquals(count, comps.size());

    ColumnComparator comp = factory.findEqualityComparatorFor(String.class);
    assertTrue(comp instanceof StringEqualsComparator);

    comp = factory.findEqualityComparatorFor(Date.class);
    assertTrue(comp instanceof DateEqualsComparator);

    comp = factory.findEqualityComparatorFor(Boolean.class);
    assertTrue(comp instanceof BooleanEqualsComparator);

  }

}
