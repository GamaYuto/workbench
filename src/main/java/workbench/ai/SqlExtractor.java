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

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import workbench.util.StringUtil;

/**
 * Takes the SQL out of the answer of the AI.
 * <br/>
 * The AI normally answers with a code block (<tt>```sql ... ```</tt>). This removes the chat formatting
 * so that only the SQL is put into the editor.
 */
public class SqlExtractor
{
  private static final Pattern CLOSED_BLOCK = Pattern.compile("```[A-Za-z0-9_+-]*[ \\t]*\\r?\\n(.*?)```", Pattern.DOTALL);
  private static final Pattern OPEN_BLOCK = Pattern.compile("^```[A-Za-z0-9_+-]*[ \\t]*\\r?\\n", Pattern.DOTALL);

  private SqlExtractor()
  {
  }

  /**
   * Returns the SQL of the first code block of the answer. If the answer has no code block,
   * the whole answer is returned.
   *
   * @return the SQL, never null
   */
  public static String extract(String answer)
  {
    if (StringUtil.isBlank(answer)) return "";

    String text = answer.trim();
    Matcher closed = CLOSED_BLOCK.matcher(text);
    if (closed.find())
    {
      return closed.group(1).trim();
    }

    // The answer was cut off before the closing marker
    Matcher open = OPEN_BLOCK.matcher(text);
    if (open.find())
    {
      return text.substring(open.end()).trim();
    }
    return text;
  }
}
