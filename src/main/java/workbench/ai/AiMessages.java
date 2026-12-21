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

import workbench.resource.ResourceMgr;

/**
 * Turns an {@link AiException} into a message that tells the user in plain words what to do.
 */
public class AiMessages
{
  private AiMessages()
  {
  }

  /**
   * @param ex     the problem
   * @param model  the model that was used (shown if the service does not know it)
   * @return the text in the language of the user, followed by the message of the service (if there is one)
   */
  public static String describe(AiException ex, String model)
  {
    String text;
    switch (ex.getKind())
    {
      case NO_KEY:
        text = ResourceMgr.getString("ErrAiNoKey");
        break;
      case BAD_KEY:
        text = ResourceMgr.getString("ErrAiBadKey");
        break;
      case MODEL_NOT_FOUND:
        text = ResourceMgr.getFormattedString("ErrAiModelNotFound", model == null ? "" : model);
        break;
      case RATE_LIMIT:
        text = ResourceMgr.getString("ErrAiRateLimit");
        break;
      case NETWORK:
        text = ResourceMgr.getString("ErrAiNetwork");
        break;
      case TIMEOUT:
        text = ResourceMgr.getString("ErrAiTimeout");
        break;
      case SERVER:
        text = ResourceMgr.getString("ErrAiServer");
        break;
      case BAD_RESPONSE:
        text = ResourceMgr.getString("ErrAiBadResponse");
        break;
      case CANCELLED:
        text = ResourceMgr.getString("ErrAiCancelled");
        break;
      default:
        text = ResourceMgr.getString("ErrAiOther");
    }

    String detail = ex.getDetail();
    if (ex.getKind() != AiException.Kind.CANCELLED && ex.getKind() != AiException.Kind.NO_KEY && !detail.isEmpty())
    {
      text += "\n" + detail;
    }
    return text;
  }
}
