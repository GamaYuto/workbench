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
package workbench.util;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class SimpleJsonParserTest
{
  @Test
  public void testScalars()
  {
    assertEquals("abc", SimpleJsonParser.parse("\"abc\""));
    assertEquals(42L, SimpleJsonParser.parse("42"));
    assertEquals(-7L, SimpleJsonParser.parse(" -7 "));
    assertEquals(1.5d, SimpleJsonParser.parse("1.5"));
    assertEquals(1000.0d, SimpleJsonParser.parse("1e3"));
    assertEquals(Boolean.TRUE, SimpleJsonParser.parse("true"));
    assertEquals(Boolean.FALSE, SimpleJsonParser.parse("false"));
    assertNull(SimpleJsonParser.parse("null"));
  }

  @Test
  public void testStringEscapes()
  {
    assertEquals("a\"b\\c/d\n\t\r\b\f", SimpleJsonParser.parse("\"a\\\"b\\\\c\\/d\\n\\t\\r\\b\\f\""));
    assertEquals("\u00f1", SimpleJsonParser.parse("\"\\u00f1\""));
    assertEquals("\u00f1andu", SimpleJsonParser.parse("\"\u00f1andu\""));
  }

  @Test
  public void testObjectsAndArrays()
  {
    Object result = SimpleJsonParser.parse("{\"b\": [1, 2, {\"x\": null}], \"a\": {}, \"c\": []}");
    Map<?, ?> map = (Map<?, ?>)result;
    // the order of the keys is preserved
    assertEquals(List.of("b", "a", "c"), List.copyOf(map.keySet()));
    List<?> list = (List<?>)map.get("b");
    assertEquals(3, list.size());
    assertEquals(1L, list.get(0));
    assertTrue(((Map<?, ?>)list.get(2)).containsKey("x"));
    assertNull(((Map<?, ?>)list.get(2)).get("x"));
    assertTrue(((Map<?, ?>)map.get("a")).isEmpty());
    assertTrue(((List<?>)map.get("c")).isEmpty());
  }

  @Test
  public void testInvalidDocuments()
  {
    String[] invalid = { "", "   ", "{", "[1, 2", "{\"a\" 1}", "{\"a\": }", "[1 2]", "\"abc", "tru", "{\"a\": 1} x", "[1,]", "\"\\q\"", "\"\\u12\"", "-", "{1: 2}" };
    for (String doc : invalid)
    {
      assertThrows(IllegalArgumentException.class, () -> SimpleJsonParser.parse(doc), "Document should be invalid: '" + doc + "'");
    }
    assertThrows(IllegalArgumentException.class, () -> SimpleJsonParser.parse(null));
  }

  @Test
  public void testNestingLimit()
  {
    String deep = "[".repeat(2000) + "]".repeat(2000);
    assertThrows(IllegalArgumentException.class, () -> SimpleJsonParser.parse(deep));
  }
}
