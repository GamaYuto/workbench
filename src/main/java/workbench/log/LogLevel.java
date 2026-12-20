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
package workbench.log;

import workbench.util.StringUtil;

public enum LogLevel
{
  error,
  warning,
  info,
  debug,
  trace;

  public static LogLevel getLevel(String type)
  {
    if (StringUtil.isBlank(type)) return error;
    if (type.equalsIgnoreCase("warn")) return warning;
    if (type.equalsIgnoreCase("warning")) return warning;
    if (type.equalsIgnoreCase("error")) return error;
    if (type.equalsIgnoreCase("info")) return info;
    if (type.equalsIgnoreCase("debug")) return debug;
    if (type.equalsIgnoreCase("trace")) return trace;
    return error;
  }

  @Override
  public String toString()
  {
    if (this == error) return "ERROR";
    if (this == warning) return "WARN";
    if (this == info) return "INFO";
    if (this == debug) return "DEBUG";
    if (this == trace) return "TRACE";
    return super.toString();
  }
}
