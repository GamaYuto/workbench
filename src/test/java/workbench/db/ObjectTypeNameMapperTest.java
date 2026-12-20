/*
 * This file is part of SQL Workbench/J, https://www.sql-workbench.eu
 *
 * Copyright 2002-2026 Thomas Kellerer.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * You may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */
package workbench.db;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ObjectTypeNameMapperTest
{

  @Test
  public void testPostgres()
  {
    ObjectTypeNameMapper mapper = new ObjectTypeNameMapper(List.of("PARTITIONED TABLE:TABLE"));
    assertNull(mapper.adjustRetrievalTypes(null));
    assertArrayEquals(new String[]{"TABLE", "PARTITIONED TABLE"}, mapper.adjustRetrievalTypes(new String[]{"TABLE"}));
    assertArrayEquals(new String[]{"TABLE", "VIEW", "DOMAIN", "PARTITIONED TABLE"}, mapper.adjustRetrievalTypes(new String[]{"TABLE", "VIEW", "DOMAIN"}));
    assertEquals("TABLE", mapper.mapInternalNameToSQL("PARTITIONED TABLE"));
    assertEquals("TABLE", mapper.mapInternalNameToSQL("TABLE"));
    assertEquals("VIEW", mapper.mapInternalNameToSQL("VIEW"));
  }

  @Test
  public void testH2()
  {
    ObjectTypeNameMapper mapper = new ObjectTypeNameMapper(List.of("BASE TABLE:TABLE"));
    assertNull(mapper.adjustRetrievalTypes(null));
    assertArrayEquals(new String[]{"TABLE", "BASE TABLE"}, mapper.adjustRetrievalTypes(new String[]{"TABLE"}));
    assertEquals("TABLE", mapper.mapInternalNameToSQL("BASE TABLE"));
    assertEquals("TABLE", mapper.mapInternalNameToSQL("TABLE"));
  }

  @Test
  public void testEmpty()
  {
    ObjectTypeNameMapper mapper = new ObjectTypeNameMapper(Collections.emptyList());
    assertNull(mapper.adjustRetrievalTypes(null));
    String[] types = new String[]{"TABLE", "VIEW"};
    assertArrayEquals(types, mapper.adjustRetrievalTypes(types));
    assertEquals("TABLE", mapper.mapInternalNameToSQL("TABLE"));
    assertEquals("VIEW", mapper.mapInternalNameToSQL("VIEW"));
  }

}
