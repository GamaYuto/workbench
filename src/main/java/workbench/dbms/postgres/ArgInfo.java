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

import java.util.ArrayList;
import java.util.List;

import workbench.util.CollectionUtil;

/**
 * A class to store information about arguments for Postgres functions and procedures.
 */
public class ArgInfo
{
  private final List<String> argNames;
  private final List<String> argTypes;
  private final List<String> argModes;
  private final int size;

  public ArgInfo(String[] names, String[] types, String[] modes)
  {
    this.argNames = CollectionUtil.arrayList(names);
    this.argTypes = CollectionUtil.arrayList(types);
    size = Math.max(argNames.size(), argTypes.size());
    if (modes == null || modes.length == 0)
    {
      int num = argTypes.size();
      argModes = new ArrayList(num);
      for (int i = 0; i < num; i++)
      {
        argModes.add("i");
      }
    }
    else
    {
      this.argModes = CollectionUtil.arrayList(modes);
    }
  }

  public int getNumArgs()
  {
    return size;
  }

  public String getArgName(int i)
  {
    if (i >= 0 && i < argNames.size())
    {
      return argNames.get(i);
    }
    return "$" + (i+1);
  }

  public String getArgType(int i)
  {
    if (i >= 0 && i < argTypes.size())
    {
      return argTypes.get(i);
    }
    return null;
  }

  public String getArgMode(int i)
  {
    if (i >= 0 && i < argModes.size())
    {
      return argModes.get(i);
    }
    return null;
  }

  public String getJDBCArgMode(int i)
  {
    return getJDBCArgMode(getArgMode(i));
  }

  public String getJDBCArgMode(String pgMode)
  {
    if (pgMode == null) return null;

    switch (pgMode)
    {
      case "i":
        return "IN";
      case "o":
        return "OUT";
      case "b":
        return "INOUT";
      case "v":
        // treat VARIADIC as input parameter
        return "IN";
      case "t":
        return "RETURN";
      default:
        break;
    }
    return null;
  }
}
