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
package workbench.util;


public enum DurationFormat
{
  /**
   * Return the number of milliseconds as is, with "ms" appended.
   */
  millis,
  
  /**
   * Convert the milliseconds to seconds, including fractional seconds.
   * e.g. 1500ms will be formatted as 1.5s
   */
  seconds,

  /**
   * Use a dynamic format that adjusts to the value of the duration.
   * Small values will be shown in seconds, larger seconds in hours, minutes, seconds.
   * Only valid information is included.
   */
  dynamic
}
