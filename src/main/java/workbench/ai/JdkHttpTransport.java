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
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

/**
 * Sends the requests with the HTTP client of the JDK.
 * <br/>
 * The proxy settings of the Java runtime are used.
 */
public class JdkHttpTransport
  implements HttpTransport
{
  private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(15);

  private final HttpClient client;

  public JdkHttpTransport()
  {
    client = HttpClient.newBuilder()
      .connectTimeout(CONNECT_TIMEOUT)
      .proxy(ProxySelector.getDefault())
      .build();
  }

  @Override
  public HttpReply send(String method, String url, Map<String, String> headers, String body, Duration timeout)
    throws IOException, InterruptedException
  {
    HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url)).timeout(timeout);
    for (Map.Entry<String, String> header : headers.entrySet())
    {
      builder.header(header.getKey(), header.getValue());
    }

    if ("POST".equals(method))
    {
      builder.POST(HttpRequest.BodyPublishers.ofString(body == null ? "" : body, StandardCharsets.UTF_8));
    }
    else
    {
      builder.GET();
    }

    HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    return new HttpReply(response.statusCode(), response.body() == null ? "" : response.body());
  }
}
