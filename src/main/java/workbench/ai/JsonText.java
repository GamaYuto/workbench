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
import java.util.Map;

import workbench.util.SimpleJsonParser;

/**
 * Small helpers to write and read the JSON that is exchanged with the AI services.
 */
public class JsonText
{
  private JsonText()
  {
  }

  /**
   * Returns the text as a JSON string including the surrounding quotes.
   */
  public static String quote(String text)
  {
    if (text == null) return "null";

    StringBuilder result = new StringBuilder(text.length() + 16);
    result.append('"');
    for (int i=0; i < text.length(); i++)
    {
      char c = text.charAt(i);
      switch (c)
      {
        case '"':
          result.append("\\\"");
          break;
        case '\\':
          result.append("\\\\");
          break;
        case '\n':
          result.append("\\n");
          break;
        case '\r':
          result.append("\\r");
          break;
        case '\t':
          result.append("\\t");
          break;
        case '\b':
          result.append("\\b");
          break;
        case '\f':
          result.append("\\f");
          break;
        default:
          if (c < 0x20 || c == '\u2028' || c == '\u2029')
          {
            result.append(String.format("\\u%04x", (int)c));
          }
          else
          {
            result.append(c);
          }
      }
    }
    result.append('"');
    return result.toString();
  }

  /**
   * Parses a JSON document.
   *
   * @return the document (see {@link SimpleJsonParser}), or null if the text is not valid JSON
   */
  public static Object parseOrNull(String json)
  {
    if (json == null || json.isBlank()) return null;
    try
    {
      return SimpleJsonParser.parse(json);
    }
    catch (IllegalArgumentException ex)
    {
      return null;
    }
  }

  /**
   * Navigates through a parsed document.
   * <br/>
   * Every element of the path is either the name of a field (for an object) or the position in a list.
   * <pre>at(root, "choices", 0, "message", "content")</pre>
   *
   * @return the element, or null if any part of the path does not exist
   */
  public static Object at(Object root, Object... path)
  {
    Object current = root;
    for (Object step : path)
    {
      if (current == null) return null;
      if (step instanceof String name && current instanceof Map<?, ?> map)
      {
        current = map.get(name);
      }
      else if (step instanceof Integer index && current instanceof List<?> list)
      {
        current = index >= 0 && index < list.size() ? list.get(index) : null;
      }
      else
      {
        return null;
      }
    }
    return current;
  }

  /**
   * Same as {@link #at(Object, Object...)}, but returns the element as text.
   *
   * @return the text, or null if the element does not exist or is not a string
   */
  public static String stringAt(Object root, Object... path)
  {
    Object value = at(root, path);
    return value instanceof String text ? text : null;
  }

  /**
   * Returns the elements of the list at the given path.
   *
   * @return the list, or an empty list if the element does not exist or is not a list
   */
  public static List<?> listAt(Object root, Object... path)
  {
    Object value = at(root, path);
    return value instanceof List<?> list ? list : List.of();
  }
}
