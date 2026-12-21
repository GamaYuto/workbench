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
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

import workbench.WbTestCase;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Sends real HTTP requests to a small server on this computer that behaves like the AI services.
 * This tests the part that the other tests replace: the real HTTP client, the headers and the encoding.
 */
public class AiHttpServerTest
  extends WbTestCase
{
  private static final String KEY = "key-for-the-test-server";
  private static final AiPrompt PROMPT = new AiPrompt("rules", "clientes de Cali \u00f1 \"x\"\nsegunda l\u00ednea");

  private HttpServer server;
  private volatile String lastMethod;
  private volatile String lastPath;
  private volatile String lastQuery;
  private volatile String lastBody;
  private volatile com.sun.net.httpserver.Headers lastHeaders;
  private volatile int status = 200;
  private volatile String answer = "{}";
  private volatile long delayMillis = 0;

  public AiHttpServerTest()
  {
    super("AiHttpServerTest");
  }

  @BeforeEach
  public void startServer()
    throws IOException
  {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/", this::handle);
    server.start();
  }

  @AfterEach
  public void stopServer()
  {
    server.stop(0);
  }

  private void handle(HttpExchange exchange)
    throws IOException
  {
    lastMethod = exchange.getRequestMethod();
    lastPath = exchange.getRequestURI().getPath();
    lastQuery = exchange.getRequestURI().getQuery();
    lastHeaders = exchange.getRequestHeaders();
    lastBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);

    if (delayMillis > 0)
    {
      try
      {
        Thread.sleep(delayMillis);
      }
      catch (InterruptedException ex)
      {
        // the client has given up
      }
    }

    byte[] bytes = answer.getBytes(StandardCharsets.UTF_8);
    exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
    try
    {
      exchange.sendResponseHeaders(status, bytes.length);
      try (OutputStream out = exchange.getResponseBody())
      {
        out.write(bytes);
      }
    }
    catch (IOException ex)
    {
      // the client has given up
    }
  }

  private String baseUrl()
  {
    return "http://127.0.0.1:" + server.getAddress().getPort();
  }

  private AiProvider provider(AiService service, Duration timeout)
  {
    return AiProviders.create(service, KEY, "test-model", baseUrl(), new JdkHttpTransport(), timeout);
  }

  private AiProvider provider(AiService service)
  {
    return provider(service, Duration.ofSeconds(10));
  }

  @Test
  public void testAnthropic()
    throws Exception
  {
    answer = "{\"content\":[{\"type\":\"text\",\"text\":\"select \\u00f1;\"}]}";
    assertEquals("select \u00f1;", provider(AiService.ANTHROPIC).complete(PROMPT));

    assertEquals("POST", lastMethod);
    assertEquals("/v1/messages", lastPath);
    assertEquals(KEY, lastHeaders.getFirst("x-api-key"));
    assertEquals("2023-06-01", lastHeaders.getFirst("anthropic-version"));
    assertTrue(lastHeaders.getFirst("Content-type").startsWith("application/json"));
    assertEquals(PROMPT.getUser(), JsonText.stringAt(JsonText.parseOrNull(lastBody), "messages", 0, "content"));
  }

  @Test
  public void testOpenAi()
    throws Exception
  {
    answer = "{\"choices\":[{\"message\":{\"content\":\"select 2;\"}}]}";
    assertEquals("select 2;", provider(AiService.OPENAI).complete(PROMPT));

    assertEquals("/v1/chat/completions", lastPath);
    assertEquals("Bearer " + KEY, lastHeaders.getFirst("Authorization"));
    assertEquals(PROMPT.getUser(), JsonText.stringAt(JsonText.parseOrNull(lastBody), "messages", 1, "content"));
  }

  @Test
  public void testDeepSeek()
    throws Exception
  {
    answer = "{\"choices\":[{\"message\":{\"content\":\"select 3;\"}}]}";
    assertEquals("select 3;", provider(AiService.DEEPSEEK).complete(PROMPT));
    assertEquals("/chat/completions", lastPath);
    assertEquals("Bearer " + KEY, lastHeaders.getFirst("Authorization"));
  }

  @Test
  public void testGemini()
    throws Exception
  {
    answer = "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"select 4;\"}]}}]}";
    assertEquals("select 4;", provider(AiService.GEMINI).complete(PROMPT));

    assertEquals("/v1beta/models/test-model:generateContent", lastPath);
    assertNull(lastQuery, "the key must not be sent in the address");
    assertEquals(KEY, lastHeaders.getFirst("x-goog-api-key"));
    assertEquals(PROMPT.getUser(), JsonText.stringAt(JsonText.parseOrNull(lastBody), "contents", 0, "parts", 0, "text"));
  }

  @Test
  public void testListModels()
    throws Exception
  {
    answer = "{\"data\":[{\"id\":\"b\"},{\"id\":\"a\"}]}";
    assertEquals(List.of("a", "b"), provider(AiService.ANTHROPIC).listModels());
    assertEquals("GET", lastMethod);
    assertEquals("/v1/models", lastPath);
    assertEquals("limit=100", lastQuery);
    assertEquals("", lastBody);
  }

  @Test
  public void testErrorAnswer()
  {
    status = 401;
    answer = "{\"error\":{\"message\":\"invalid key\"}}";
    AiException ex = assertThrows(AiException.class, () -> provider(AiService.OPENAI).complete(PROMPT));
    assertEquals(AiException.Kind.BAD_KEY, ex.getKind());
    assertEquals(401, ex.getHttpStatus());
    assertEquals("invalid key", ex.getDetail());
  }

  @Test
  public void testSlowServer()
  {
    delayMillis = 3000;
    long start = System.currentTimeMillis();
    AiException ex = assertThrows(AiException.class, () -> provider(AiService.OPENAI, Duration.ofSeconds(1)).complete(PROMPT));
    assertEquals(AiException.Kind.TIMEOUT, ex.getKind());
    assertTrue(System.currentTimeMillis() - start < 2900, "must not wait for the slow answer");
  }

  @Test
  public void testServerThatIsNotThere()
  {
    String unused = baseUrl();
    server.stop(0);
    AiProvider provider = AiProviders.create(AiService.OPENAI, KEY, "m", unused, new JdkHttpTransport(), Duration.ofSeconds(5));
    AiException ex = assertThrows(AiException.class, () -> provider.complete(PROMPT));
    assertEquals(AiException.Kind.NETWORK, ex.getKind());
  }

  @Test
  public void testCancelWhileWaiting()
    throws Exception
  {
    delayMillis = 5000;
    final AiProvider provider = provider(AiService.OPENAI);
    final AiException[] error = new AiException[1];
    Thread worker = new Thread(() ->
    {
      try
      {
        provider.complete(PROMPT);
      }
      catch (AiException ex)
      {
        error[0] = ex;
      }
    });
    worker.start();
    Thread.sleep(500);
    worker.interrupt();
    worker.join(3000);

    assertFalse(worker.isAlive(), "the request must stop when the thread is interrupted");
    assertNotNull(error[0]);
    assertEquals(AiException.Kind.CANCELLED, error[0].getKind());
  }
}
