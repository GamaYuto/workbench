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

import workbench.interfaces.ScripterOutput;

public class StringBuilderOutput
  implements ScripterOutput
{
  private final StringBuilder content;

  public StringBuilderOutput()
  {
    content = new StringBuilder();
  }

  public StringBuilderOutput(int size)
  {
    content = new StringBuilder(size);
  }

  @Override
  public void append(CharSequence text)
  {
    if (text == null) return;
    content.append(text);
  }

  @Override
  public String toString()
  {
    return content.toString();
  }

  @Override
  public String getSummary()
  {
    return content.toString();
  }

}
