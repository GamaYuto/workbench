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
package workbench.dbms.postgres;

/**
 * A class representing a single argument for a function or procedure in Postgres.
 */
class PGArg
{
  static enum ArgMode
  {
    in,
    out,
    inout,
    returnValue;
  };

  public final String argType;
  public final ArgMode argMode;

  PGArg(String type, String mode)
  {
    if (type.equals("character varying"))
    {
      argType = "varchar";
    }
    else
    {
      argType = type;
    }
    if ("inout".equalsIgnoreCase(mode))
    {
      argMode = ArgMode.inout;
    }
    else if ("out".equalsIgnoreCase(mode))
    {
      argMode = ArgMode.out;
    }
    else if ("return".equalsIgnoreCase(mode))
    {
      argMode = ArgMode.returnValue;
    }
    else
    {
      argMode = ArgMode.in;
    }
  }

}
