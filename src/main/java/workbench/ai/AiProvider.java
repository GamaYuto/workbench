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

/**
 * Talks to one AI service.
 *
 * @see AiProviders
 */
public interface AiProvider
{
  AiService getService();

  String getModel();

  /**
   * Sends the prompt to the AI and waits for the answer.
   * <br/>
   * This blocks until the service has answered, it must not be called in the event dispatching thread.
   * If the thread is interrupted, the request is cancelled.
   *
   * @return the text of the answer
   */
  String complete(AiPrompt prompt)
    throws AiException;

  /**
   * Asks the service which models are available for the configured key.
   *
   * @return the names of the models, sorted
   */
  List<String> listModels()
    throws AiException;

  /**
   * Checks the key and the model with a very small request.
   *
   * @return the (short) answer of the AI
   */
  default String ping()
    throws AiException
  {
    return complete(new AiPrompt("Answer with the single word OK.", "ping"));
  }
}
