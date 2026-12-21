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

/**
 * A problem while talking to an AI service.
 * <br/>
 * The {@link Kind} tells what went wrong, so that a clear message can be shown to the user.
 * The detail is the message that was sent by the service (it never contains the API key).
 *
 * @see AiMessages
 */
public class AiException
  extends Exception
{
  public enum Kind
  {
    /** There is no API key configured */
    NO_KEY,
    /** The service does not accept the key */
    BAD_KEY,
    /** The service does not know the model */
    MODEL_NOT_FOUND,
    /** Too many requests, or the quota of the account is used up */
    RATE_LIMIT,
    /** No connection to the service */
    NETWORK,
    /** The service did not answer in time */
    TIMEOUT,
    /** The service has a problem (HTTP 5xx) */
    SERVER,
    /** The answer could not be understood or contains no text */
    BAD_RESPONSE,
    /** The user cancelled the request */
    CANCELLED,
    OTHER
  }

  private final Kind kind;
  private final int httpStatus;
  private final String detail;

  public AiException(Kind kind, String detail)
  {
    this(kind, 0, detail, null);
  }

  public AiException(Kind kind, String detail, Throwable cause)
  {
    this(kind, 0, detail, cause);
  }

  public AiException(Kind kind, int httpStatus, String detail)
  {
    this(kind, httpStatus, detail, null);
  }

  private AiException(Kind kind, int httpStatus, String detail, Throwable cause)
  {
    super(kind + (httpStatus > 0 ? " (HTTP " + httpStatus + ")" : "") + (detail == null || detail.isEmpty() ? "" : ": " + detail), cause);
    this.kind = kind;
    this.httpStatus = httpStatus;
    this.detail = detail == null ? "" : detail;
  }

  public Kind getKind()
  {
    return kind;
  }

  /**
   * The HTTP status code of the answer, or 0 if there was no answer.
   */
  public int getHttpStatus()
  {
    return httpStatus;
  }

  /**
   * The message of the service or of the network, may be empty.
   */
  public String getDetail()
  {
    return detail;
  }
}
