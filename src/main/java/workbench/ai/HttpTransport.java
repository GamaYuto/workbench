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
import java.time.Duration;
import java.util.Map;

/**
 * Sends one HTTP request. This is a separate interface so that the AI services can be tested
 * without a network connection.
 */
public interface HttpTransport
{
  /**
   * The answer of the server.
   *
   * @param status  the HTTP status code
   * @param body    the text of the answer, never null
   */
  record HttpReply(int status, String body)
  {
    public boolean isSuccess()
    {
      return status >= 200 && status < 300;
    }
  }

  /**
   * Sends a request and waits for the complete answer.
   *
   * @param method   GET or POST
   * @param url      the complete address
   * @param headers  the HTTP headers
   * @param body     the text to send (only for POST), may be null
   * @param timeout  how long to wait for the answer
   */
  HttpReply send(String method, String url, Map<String, String> headers, String body, Duration timeout)
    throws IOException, InterruptedException;
}
