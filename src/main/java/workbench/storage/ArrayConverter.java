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
package workbench.storage;

import java.sql.Array;
import java.sql.SQLException;
import java.sql.Struct;

/**
 * A class for a generic toString() method on java.sql.Array values.
 */
public class ArrayConverter
{
  private static final char[] DEFAULT_ARG_CHARACTERS = new char[]{'[',']'};
  private static final char[] ORACLE_ARG_CHARACTERS = new char[]{'(',')'};

  public static String getArrayDisplay(Object value, String dbmsType, boolean showType, boolean isOracle)
    throws SQLException
  {
    if (value == null) return null;

    char[] parentheses;
    if (isOracle)
    {
      parentheses = ORACLE_ARG_CHARACTERS;
    }
    else
    {
      parentheses = DEFAULT_ARG_CHARACTERS;
    }

    Object[] elements = null;
    String prefix = "";
    if (value instanceof Array ar)
    {
      elements = (Object[])ar.getArray();
      prefix = dbmsType;
    }
    else if (value instanceof Object[] objects)
    {
      // this is for H2
      elements = objects;
    }

    if (elements != null)
    {
      int len = elements.length;
      StringBuilder sb = new StringBuilder(len * 10);
      if (showType)
      {
        sb.append(prefix);
      }
      sb.append(parentheses[0]);
      StructConverter conv = StructConverter.getInstance();

      for (int x=0; x < len; x++)
      {
        if (x > 0) sb.append(',');
        if (elements[x] == null)
        {
          sb.append("NULL");
        }
        else if (elements[x] instanceof Struct struct)
        {
          sb.append(conv.getStructDisplay(struct, isOracle));
        }
        else
        {
          conv.appendValue(sb, elements[x]);
        }
      }
      sb.append(parentheses[1]);
      return sb.toString();
    }
    return value.toString();
  }
}
