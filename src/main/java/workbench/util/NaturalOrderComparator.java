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

/*
 * This class is taken from: https://github.com/paour/natorder
 *
 * Changes to the original implementation done for SQL Workbench/J:
 *
 * - remove demo methods.
 * - changed static methods to instance methods
 * - implement Comparator<String> instead of just Comparator
 * - properly deal with null values
 * - allow case insensitive comparison
 */
import java.util.*;

public class NaturalOrderComparator
  implements Comparator<String>
{
  private boolean ignoreCase = true;

  public NaturalOrderComparator(boolean ignoreCase)
  {
    this.ignoreCase = ignoreCase;
  }

  @Override
  public int compare(String a, String b)
  {
    return compare(a, b, this.ignoreCase);
  }

  public int compare(String a, String b, boolean ignoreCase)
  {
    if (a == null && b == null) return 0;
    if (a == null && b != null) return 1;
    if (a != null && b == null) return -1;

    if (ignoreCase)
    {
      a = a.toLowerCase();
      b = b.toLowerCase();
    }

    int ia = 0, ib = 0;
    int nza = 0, nzb = 0;
    char ca, cb;

    while (true)
    {
      // Only count the number of zeroes leading the last number compared
      nza = nzb = 0;

      ca = charAt(a, ia);
      cb = charAt(b, ib);

      // skip over leading spaces or zeros
      while (Character.isSpaceChar(ca) || ca == '0')
      {
        if (ca == '0')
        {
          nza++;
        }
        else
        {
          // Only count consecutive zeroes
          nza = 0;
        }

        ca = charAt(a, ++ia);
      }

      while (Character.isSpaceChar(cb) || cb == '0')
      {
        if (cb == '0')
        {
          nzb++;
        }
        else
        {
          // Only count consecutive zeroes
          nzb = 0;
        }

        cb = charAt(b, ++ib);
      }

      // Process run of digits
      if (Character.isDigit(ca) && Character.isDigit(cb))
      {
        int bias = compareRight(a.substring(ia), b.substring(ib));
        if (bias != 0)
        {
          return bias;
        }
      }

      if (ca == 0 && cb == 0)
      {
        // The strings compare the same. Perhaps the caller
        // will want to call strcmp to break the tie.
        return compareEqual(a, b, nza, nzb);
      }
      if (ca < cb)
      {
        return -1;
      }
      if (ca > cb)
      {
        return +1;
      }

      ++ia;
      ++ib;
    }
  }

  private int compareRight(String a, String b)
  {
    int bias = 0, ia = 0, ib = 0;

    // The longest run of digits wins. That aside, the greatest
    // value wins, but we can't know that it will until we've scanned
    // both numbers to know that they have the same magnitude, so we
    // remember it in BIAS.
    for (;; ia++, ib++)
    {
      char ca = charAt(a, ia);
      char cb = charAt(b, ib);

      if (!isDigit(ca) && !isDigit(cb))
      {
        return bias;
      }
      if (!isDigit(ca))
      {
        return -1;
      }
      if (!isDigit(cb))
      {
        return +1;
      }
      if (ca == 0 && cb == 0)
      {
        return bias;
      }

      if (bias == 0)
      {
        if (ca < cb)
        {
          bias = -1;
        }
        else if (ca > cb)
        {
          bias = +1;
        }
      }
    }
  }

  private boolean isDigit(char c)
  {
    return Character.isDigit(c) || c == '.' || c == ',';
  }

  private char charAt(String s, int i)
  {
    return i >= s.length() ? 0 : s.charAt(i);
  }

  private int compareEqual(String a, String b, int nza, int nzb)
  {
    if (nza - nzb != 0) return nza - nzb;
    if (a.length() == b.length()) return a.compareTo(b);

    return a.length() - b.length();
  }

}
