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
package workbench.sql.wbcommands;

import workbench.interfaces.ResultLogger;

import workbench.util.MessageBuffer;

public class StringResultLogger
  implements ResultLogger
{
  private final MessageBuffer messages = new MessageBuffer();

  @Override
  public void clearLog()
  {
    messages.clear();
  }

  @Override
  public void appendToLog(CharSequence msg)
  {
    if (msg != null) messages.append(msg);
  }

  @Override
  public void showLogMessage(CharSequence msg)
  {
    messages.clear();
    if (msg != null) messages.append(msg);
  }

  public MessageBuffer getMessages()
  {
    return messages;
  }

}
