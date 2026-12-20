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

import java.math.BigDecimal;
import java.math.BigInteger;

public class NumberUtil
{

  /**
   * Compare two Numbers regardless of their actual class.
   * This works around the problem that e.g. BigInteger cannot be compared to a BigDecimal.
   * The equals method would return false.
   * <br/>
   * When comparing data across different DBMS (and thus JDBC drivers), values
   * that are "equal" might otherwise not be considered equal e.g. an ID=42 in Oracle
   * stored as NUMBER(38) would not be equal to an ID=42 stored in an integer column
   * in Postgres as both drivers use a different representation class.
   * <br/>
   * The comparison is done by converting both values to BigDecimal and then using equals()
   * on those instances.
   *
   * @param one   the first value
   * @param other the second value
   *
   * @return true, if both numbers are equals
   */
  public static boolean valuesAreEqual(Number one, Number other)
  {
    if (one.getClass() == other.getClass())
    {
      return one.equals(other);
    }

    Number first = makeBigDecimal(one);
    Number second = makeBigDecimal(other);
    return first.equals(second);
  }

  protected static Number makeBigDecimal(Number value)
  {
    if (value instanceof BigDecimal) return value;

    if (value instanceof BigInteger bigInteger)
    {
      return new BigDecimal(bigInteger);
    }
    if (value instanceof Integer integer)
    {
      return new BigDecimal(integer);
    }
    if (value instanceof Long aLong)
    {
      return new BigDecimal(aLong);
    }
    if (value instanceof Double aDouble)
    {
      return new BigDecimal(aDouble);
    }
    if (value instanceof Byte aByte)
    {
      return new BigDecimal(aByte.intValue());
    }
    if (value instanceof Short aShort)
    {
      return new BigDecimal(aShort.intValue());
    }
    if (value instanceof Float aFloat)
    {
      return new BigDecimal(aFloat.doubleValue());
    }
    return value;
  }

}
