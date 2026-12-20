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
package workbench.storage;

import java.sql.Types;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class NamedSortDefinitionTest
{

  @Test
  public void testGetDefinitionString()
  {
    String[] columns = new String[] { "lastname", "firstname" };
    boolean[] asc = new boolean[] { true, false };

    NamedSortDefinition def = new NamedSortDefinition(columns, asc);

    String result = def.getDefinitionString();
    String expected = "ignoreCase:false,\"lastname;a\",\"firstname;d\"";
    assertEquals(expected, result);

    NamedSortDefinition newDef = NamedSortDefinition.parseDefinitionString(result);
    assertEquals(expected, newDef.getDefinitionString());
  }

  @Test
  public void testInvalidSort()
  {
    String[] columns = new String[] { "lastname", "firstname" };
    boolean[] asc = new boolean[] { true, false };

    NamedSortDefinition def = new NamedSortDefinition(columns, asc);
    DataStore ds = new DataStore(new String[] {"first_name", "lastname"}, new int[] { Types.VARCHAR, Types.VARCHAR } );
    SortDefinition sort = def.getSortDefinition(ds);
    assertTrue(sort.isEmpty());
  }

}
