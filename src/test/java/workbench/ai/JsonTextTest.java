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
package workbench.ai;

import java.util.List;

import workbench.WbTestCase;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class JsonTextTest
  extends WbTestCase
{
  public JsonTextTest()
  {
    super("JsonTextTest");
  }

  @Test
  public void testQuote()
  {
    assertEquals("\"abc\"", JsonText.quote("abc"));
    assertEquals("\"a\\\"b\"", JsonText.quote("a\"b"));
    assertEquals("\"a\\\\b\"", JsonText.quote("a\\b"));
    assertEquals("\"line1\\nline2\\r\\n\\ttab\"", JsonText.quote("line1\nline2\r\n\ttab"));
    assertEquals("\"\\u0001\"", JsonText.quote("\u0001"));
    assertEquals("null", JsonText.quote(null));
    assertEquals("\"\"", JsonText.quote(""));
  }

  @Test
  public void testQuoteCanBeReadAgain()
  {
    String text = "select 'a' || \"b\" from t\nwhere x = '\\' -- \u00f1 \u00e9 \u20ac \u2028 \t end";
    Object parsed = JsonText.parseOrNull("{\"x\":" + JsonText.quote(text) + "}");
    assertEquals(text, JsonText.stringAt(parsed, "x"));
  }

  @Test
  public void testNavigation()
  {
    Object json = JsonText.parseOrNull("{\"choices\":[{\"message\":{\"content\":\"hi\"}},{\"x\":1}],\"n\":5}");
    assertEquals("hi", JsonText.stringAt(json, "choices", 0, "message", "content"));
    assertNull(JsonText.stringAt(json, "choices", 1, "message", "content"));
    assertNull(JsonText.stringAt(json, "choices", 7, "message"));
    assertNull(JsonText.stringAt(json, "missing"));
    assertNull(JsonText.stringAt(json, "n"), "a number is not a string");
    assertEquals(2, JsonText.listAt(json, "choices").size());
    assertTrue(JsonText.listAt(json, "n").isEmpty());
    assertTrue(JsonText.listAt(null, "choices").isEmpty());
    assertNull(JsonText.at(json, 0));
  }

  @Test
  public void testParseOrNull()
  {
    assertNull(JsonText.parseOrNull(null));
    assertNull(JsonText.parseOrNull("  "));
    assertNull(JsonText.parseOrNull("<html>Bad gateway</html>"));
    assertEquals(List.of(1L, 2L), JsonText.parseOrNull("[1, 2]"));
  }
}
