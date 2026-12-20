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

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import workbench.gui.editor.SearchAndReplace;


public class Replacer
{
  private final String searchValue;
  private final String replacement;
  private boolean isRegex;
  private Pattern replacePattern;
  private boolean ignoreCase = true;

  public Replacer(String value, String replaceWith, boolean ignoreCase, boolean useRegex)
  {
    this.searchValue = value;
    this.replacement = replaceWith;
    this.isRegex = useRegex;
    this.ignoreCase = ignoreCase;
    initPattern();
  }

  private void initPattern()
  {
    String pattern = SearchAndReplace.getSearchExpression(searchValue, ignoreCase, false, isRegex);
    replacePattern = Pattern.compile(pattern);
  }

  public void setIgnoreCase(boolean flag)
  {
    this.ignoreCase = flag;
    initPattern();
  }

  public String replace(String input)
  {
    if (StringUtil.isEmpty(input)) return input;
    Matcher matcher = replacePattern.matcher(input);
    return matcher.replaceAll(replacement);
  }

}
