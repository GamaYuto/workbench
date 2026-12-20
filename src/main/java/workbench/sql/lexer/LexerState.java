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
package workbench.sql.lexer;


public class LexerState
{
  private int parenthesesCount;

  public LexerState()
  {
  }

  public LexerState(int initialCount)
  {
    this.parenthesesCount = initialCount;
  }

  public void visit(SQLToken token)
  {
    if (token == null) return;
    String text = token.getText();
    if (text.equals("("))
    {
      parenthesesCount ++;
    }
    else if (text.equals(")"))
    {
      parenthesesCount --;
    }
  }

  public int getParenthesesCount()
  {
    return parenthesesCount;
  }

  public boolean inParentheses()
  {
    return parenthesesCount > 0;
  }
  
}
