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

import workbench.interfaces.CharacterSequence;

/**
 * An implementation of the CharacterSequence interface based on a String as the source.
 *
 * @see FileMappedSequence
 */
public class StringSequence
  implements CharacterSequence
{
  private CharSequence source;

  /**
   * Create a StringSequence based on the given String
   */
  public StringSequence(CharSequence s)
  {
    this.source = s;
  }

  @Override
  public void done()
  {
    this.source = null;
  }

  @Override
  public int length()
  {
    return source.length();
  }

  @Override
  public char charAt(int index)
  {
    return this.source.charAt(index);
  }

  @Override
  public CharSequence subSequence(int start, int end)
  {
    return this.source.subSequence(start, end);
  }

}
