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

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * ChatGPT (OpenAI) and DeepSeek: <tt>POST /chat/completions</tt>.
 * <br/>
 * DeepSeek uses the same format as OpenAI. Only the address and the key are different.
 * <br/>
 * The request does not set the maximum number of tokens or the temperature on purpose: the newer models
 * of OpenAI reject some of these parameters, and the defaults of the service are fine for a SQL statement.
 */
class OpenAiProvider
  extends AbstractAiProvider
{
  // models of OpenAI that can not be used to write SQL
  private static final Set<String> NOT_FOR_CHAT = Set.of(
    "embedding", "whisper", "tts", "dall-e", "moderation", "image", "audio", "realtime", "transcribe",
    "davinci", "babbage", "sora", "speech");

  OpenAiProvider(AiService service, String apiKey, String model, String baseUrl, HttpTransport transport, Duration timeout)
  {
    super(service, apiKey, model, baseUrl, transport, timeout);
  }

  @Override
  protected String completionUrl()
  {
    return getApiUrl() + "/chat/completions";
  }

  @Override
  protected String modelsUrl()
  {
    return getApiUrl() + "/models";
  }

  @Override
  protected Map<String, String> headers()
  {
    Map<String, String> headers = new LinkedHashMap<>();
    headers.put("Authorization", "Bearer " + getApiKey());
    headers.put("Content-Type", "application/json");
    return headers;
  }

  @Override
  protected String buildRequestBody(AiPrompt prompt)
  {
    return "{" +
      "\"model\":" + JsonText.quote(getModel()) + "," +
      "\"messages\":[" +
        "{\"role\":\"system\",\"content\":" + JsonText.quote(prompt.getSystem()) + "}," +
        "{\"role\":\"user\",\"content\":" + JsonText.quote(prompt.getUser()) + "}" +
      "]}";
  }

  @Override
  protected String parseAnswer(Object json)
  {
    Object content = JsonText.at(json, "choices", 0, "message", "content");
    if (content instanceof String text)
    {
      return text;
    }
    if (content instanceof List<?> parts)
    {
      // some services return the content as a list of parts
      StringBuilder result = new StringBuilder();
      for (Object part : parts)
      {
        String text = JsonText.stringAt(part, "text");
        if (text != null) result.append(text);
      }
      return result.length() == 0 ? null : result.toString();
    }
    return null;
  }

  @Override
  protected List<String> parseModels(Object json)
  {
    List<String> result = new ArrayList<>();
    for (Object entry : JsonText.listAt(json, "data"))
    {
      String id = JsonText.stringAt(entry, "id");
      if (id == null) continue;
      if (getService() == AiService.OPENAI && !isChatModel(id)) continue;
      result.add(id);
    }
    return result;
  }

  static boolean isChatModel(String id)
  {
    String lower = id.toLowerCase(Locale.ROOT);
    for (String word : NOT_FOR_CHAT)
    {
      if (lower.contains(word)) return false;
    }
    return true;
  }
}
