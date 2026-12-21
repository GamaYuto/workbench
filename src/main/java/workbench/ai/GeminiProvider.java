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
import java.util.regex.Pattern;

/**
 * Gemini (Google): <tt>POST /v1beta/models/{model}:generateContent</tt>.
 */
class GeminiProvider
  extends AbstractAiProvider
{
  private static final String MODEL_PREFIX = "models/";
  private static final Pattern VALID_MODEL = Pattern.compile("[A-Za-z0-9._-]+");

  GeminiProvider(String apiKey, String model, String baseUrl, HttpTransport transport, Duration timeout)
  {
    super(AiService.GEMINI, apiKey, model, baseUrl, transport, timeout);
  }

  /**
   * The list of models returns names like <tt>models/gemini-flash</tt>, the prefix is not part of the model name.
   */
  private String modelId()
  {
    String id = getModel();
    return id.startsWith(MODEL_PREFIX) ? id.substring(MODEL_PREFIX.length()) : id;
  }

  @Override
  protected String completionUrl()
    throws AiException
  {
    String id = modelId();
    if (!VALID_MODEL.matcher(id).matches())
    {
      throw new AiException(AiException.Kind.MODEL_NOT_FOUND, "invalid model name: " + id);
    }
    return getApiUrl() + "/models/" + id + ":generateContent";
  }

  @Override
  protected String modelsUrl()
  {
    return getApiUrl() + "/models?pageSize=1000";
  }

  @Override
  protected Map<String, String> headers()
  {
    Map<String, String> headers = new LinkedHashMap<>();
    headers.put("x-goog-api-key", getApiKey());
    headers.put("Content-Type", "application/json");
    return headers;
  }

  @Override
  protected String buildRequestBody(AiPrompt prompt)
  {
    return "{" +
      "\"systemInstruction\":{\"parts\":[{\"text\":" + JsonText.quote(prompt.getSystem()) + "}]}," +
      "\"contents\":[{\"role\":\"user\",\"parts\":[{\"text\":" + JsonText.quote(prompt.getUser()) + "}]}]" +
      "}";
  }

  @Override
  protected String parseAnswer(Object json)
    throws AiException
  {
    StringBuilder text = new StringBuilder();
    for (Object part : JsonText.listAt(json, "candidates", 0, "content", "parts"))
    {
      String value = JsonText.stringAt(part, "text");
      if (value != null) text.append(value);
    }
    if (text.length() > 0) return text.toString();

    String blocked = JsonText.stringAt(json, "promptFeedback", "blockReason");
    if (blocked != null)
    {
      throw new AiException(AiException.Kind.BAD_RESPONSE, "the request was blocked by the service: " + blocked);
    }
    String finish = JsonText.stringAt(json, "candidates", 0, "finishReason");
    if (finish != null && !"STOP".equals(finish))
    {
      throw new AiException(AiException.Kind.BAD_RESPONSE, "the service did not return an answer: " + finish);
    }
    return null;
  }

  @Override
  protected List<String> parseModels(Object json)
  {
    List<String> result = new ArrayList<>();
    for (Object entry : JsonText.listAt(json, "models"))
    {
      String name = JsonText.stringAt(entry, "name");
      if (name == null) continue;

      // only models that can generate text are interesting
      List<?> methods = JsonText.listAt(entry, "supportedGenerationMethods");
      if (!methods.isEmpty() && !methods.contains("generateContent")) continue;

      result.add(name.startsWith(MODEL_PREFIX) ? name.substring(MODEL_PREFIX.length()) : name);
    }
    return result;
  }

  @Override
  protected boolean isKeyProblem(int status, String message)
  {
    if (super.isKeyProblem(status, message)) return true;

    // an invalid key is reported as "400 Bad Request: API key not valid"
    String lower = message.toLowerCase(Locale.ROOT);
    return status == 400 && (lower.contains("api key not valid") || lower.contains("api_key_invalid"));
  }
}
