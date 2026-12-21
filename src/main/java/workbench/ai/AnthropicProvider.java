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
import java.util.Map;

/**
 * Claude (Anthropic): <tt>POST /v1/messages</tt>.
 */
class AnthropicProvider
  extends AbstractAiProvider
{
  static final String API_VERSION = "2023-06-01";
  static final int MAX_TOKENS = 4096;

  AnthropicProvider(String apiKey, String model, String baseUrl, HttpTransport transport, Duration timeout)
  {
    super(AiService.ANTHROPIC, apiKey, model, baseUrl, transport, timeout);
  }

  @Override
  protected String completionUrl()
  {
    return getApiUrl() + "/messages";
  }

  @Override
  protected String modelsUrl()
  {
    return getApiUrl() + "/models?limit=100";
  }

  @Override
  protected Map<String, String> headers()
  {
    Map<String, String> headers = new LinkedHashMap<>();
    headers.put("x-api-key", getApiKey());
    headers.put("anthropic-version", API_VERSION);
    headers.put("content-type", "application/json");
    return headers;
  }

  @Override
  protected String buildRequestBody(AiPrompt prompt)
  {
    return "{" +
      "\"model\":" + JsonText.quote(getModel()) + "," +
      "\"max_tokens\":" + MAX_TOKENS + "," +
      "\"system\":" + JsonText.quote(prompt.getSystem()) + "," +
      "\"messages\":[{\"role\":\"user\",\"content\":" + JsonText.quote(prompt.getUser()) + "}]" +
      "}";
  }

  @Override
  protected String parseAnswer(Object json)
  {
    StringBuilder text = new StringBuilder();
    for (Object block : JsonText.listAt(json, "content"))
    {
      if ("text".equals(JsonText.stringAt(block, "type")))
      {
        String part = JsonText.stringAt(block, "text");
        if (part != null) text.append(part);
      }
    }
    return text.length() == 0 ? null : text.toString();
  }

  @Override
  protected List<String> parseModels(Object json)
  {
    List<String> result = new ArrayList<>();
    for (Object entry : JsonText.listAt(json, "data"))
    {
      String id = JsonText.stringAt(entry, "id");
      if (id != null) result.add(id);
    }
    return result;
  }
}
