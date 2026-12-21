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

import java.io.IOException;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import workbench.ai.HttpTransport.HttpReply;

import workbench.util.StringUtil;

/**
 * The part that is the same for all AI services: sending the request, mapping errors to a {@link AiException.Kind}
 * and reading the answer.
 * <br/>
 * The subclasses know the format of one service: the address, the headers, the JSON that is sent and the
 * place of the text in the answer.
 */
abstract class AbstractAiProvider
  implements AiProvider
{
  private static final int MAX_DETAIL_LENGTH = 300;
  private static final int MIN_KEY_LENGTH_TO_HIDE = 8;

  private final AiService service;
  private final String apiKey;
  private final String model;
  private final String baseUrl;
  private final HttpTransport transport;
  private final Duration timeout;

  protected AbstractAiProvider(AiService service, String apiKey, String model, String baseUrl, HttpTransport transport, Duration timeout)
  {
    this.service = service;
    this.apiKey = apiKey == null ? "" : apiKey.trim();
    this.model = model == null ? "" : model.trim();
    String url = StringUtil.isBlank(baseUrl) ? service.getDefaultBaseUrl() : baseUrl.trim();
    while (url.endsWith("/")) url = url.substring(0, url.length() - 1);
    this.baseUrl = url;
    this.transport = transport;
    this.timeout = timeout;
  }

  @Override
  public AiService getService()
  {
    return service;
  }

  @Override
  public String getModel()
  {
    return model;
  }

  protected String getApiKey()
  {
    return apiKey;
  }

  /**
   * The address of the service including the fixed part of the path, e.g. <tt>https://api.openai.com/v1</tt>.
   */
  protected String getApiUrl()
  {
    return baseUrl + service.getApiPath();
  }

  protected abstract String completionUrl()
    throws AiException;

  protected abstract String modelsUrl();

  protected abstract Map<String, String> headers();

  protected abstract String buildRequestBody(AiPrompt prompt);

  /**
   * Returns the text of the answer.
   *
   * @return the text, or null if the answer does not contain any text
   */
  protected abstract String parseAnswer(Object json)
    throws AiException;

  protected abstract List<String> parseModels(Object json);

  /**
   * Returns true if the service rejected the API key.
   */
  protected boolean isKeyProblem(int status, String message)
  {
    return status == 401 || status == 403;
  }

  @Override
  public String complete(AiPrompt prompt)
    throws AiException
  {
    checkReady();
    HttpReply reply = call("POST", completionUrl(), buildRequestBody(prompt));
    Object json = JsonText.parseOrNull(reply.body());
    if (json == null)
    {
      throw new AiException(AiException.Kind.BAD_RESPONSE, "the answer is not valid JSON");
    }

    String answer = parseAnswer(json);
    if (StringUtil.isBlank(answer))
    {
      throw new AiException(AiException.Kind.BAD_RESPONSE, "the answer does not contain any text");
    }
    return answer;
  }

  @Override
  public List<String> listModels()
    throws AiException
  {
    if (apiKey.isEmpty()) throw new AiException(AiException.Kind.NO_KEY, "");

    HttpReply reply = call("GET", modelsUrl(), null);
    Object json = JsonText.parseOrNull(reply.body());
    if (json == null)
    {
      throw new AiException(AiException.Kind.BAD_RESPONSE, "the list of models is not valid JSON");
    }
    List<String> result = new ArrayList<>(parseModels(json));
    result.sort(String.CASE_INSENSITIVE_ORDER);
    return result;
  }

  private void checkReady()
    throws AiException
  {
    if (apiKey.isEmpty()) throw new AiException(AiException.Kind.NO_KEY, "");
    if (model.isEmpty()) throw new AiException(AiException.Kind.MODEL_NOT_FOUND, "no model name was entered");
  }

  private HttpReply call(String method, String url, String body)
    throws AiException
  {
    HttpReply reply;
    try
    {
      reply = transport.send(method, url, headers(), body, timeout);
    }
    catch (HttpTimeoutException ex)
    {
      throw new AiException(AiException.Kind.TIMEOUT, "no answer after " + timeout.toSeconds() + " seconds", ex);
    }
    catch (InterruptedException ex)
    {
      Thread.currentThread().interrupt();
      throw new AiException(AiException.Kind.CANCELLED, "", ex);
    }
    catch (IOException ex)
    {
      String message = ex.getClass().getSimpleName() + (ex.getMessage() == null ? "" : ": " + ex.getMessage());
      throw new AiException(AiException.Kind.NETWORK, redact(message), ex);
    }
    catch (IllegalArgumentException ex)
    {
      throw new AiException(AiException.Kind.OTHER, "invalid address: " + redact(url), ex);
    }

    if (reply.isSuccess()) return reply;
    throw createError(reply);
  }

  private AiException createError(HttpReply reply)
  {
    int status = reply.status();
    String message = errorMessage(reply.body());

    AiException.Kind kind;
    if (isKeyProblem(status, message))
    {
      kind = AiException.Kind.BAD_KEY;
    }
    else if (status == 404 || (status == 400 && looksLikeUnknownModel(message)))
    {
      kind = AiException.Kind.MODEL_NOT_FOUND;
    }
    else if (status == 429 || status == 402)
    {
      kind = AiException.Kind.RATE_LIMIT;
    }
    else if (status >= 500)
    {
      kind = AiException.Kind.SERVER;
    }
    else
    {
      kind = AiException.Kind.OTHER;
    }
    return new AiException(kind, status, message);
  }

  private static boolean looksLikeUnknownModel(String message)
  {
    String lower = message.toLowerCase(Locale.ROOT);
    return lower.contains("model") && (lower.contains("not exist") || lower.contains("not found") || lower.contains("does not exist"));
  }

  /**
   * Extracts the message of an error answer. All services use <tt>{"error": {"message": "..."}}</tt>.
   */
  String errorMessage(String body)
  {
    Object json = JsonText.parseOrNull(body);
    String message = JsonText.stringAt(json, "error", "message");
    if (message == null) message = JsonText.stringAt(json, "error");
    if (message == null) message = JsonText.stringAt(json, "message");
    if (message == null) message = body == null ? "" : body.trim();

    message = redact(message).replaceAll("\\s+", " ").trim();
    if (message.length() > MAX_DETAIL_LENGTH) message = message.substring(0, MAX_DETAIL_LENGTH) + "...";
    return message;
  }

  /**
   * Makes sure the API key is never shown, not in a message and not in the log.
   */
  protected String redact(String text)
  {
    if (text == null) return "";
    if (apiKey.length() < MIN_KEY_LENGTH_TO_HIDE) return text;
    return text.replace(apiKey, "***");
  }
}
