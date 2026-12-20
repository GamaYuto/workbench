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
package workbench.gui.explain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Formatting helpers for the values of an execution plan.
 */
public class PlanFormat
{
  private PlanFormat()
  {
  }

  /**
   * Format a number with at most three decimal digits and without grouping.
   * The result does not depend on the locale, so that it can be compared with the
   * values in the (JSON) plan.
   */
  public static String formatNumber(double value)
  {
    if (Double.isNaN(value) || Double.isInfinite(value)) return Double.toString(value);
    BigDecimal number = BigDecimal.valueOf(value).setScale(3, RoundingMode.HALF_UP).stripTrailingZeros();
    if (number.scale() < 0)
    {
      number = number.setScale(0);
    }
    return number.toPlainString();
  }

  /**
   * Format a value of a plan node: numbers are formatted using {@link #formatNumber(double)}
   * everything else is converted to a string.
   */
  public static String formatValue(Object value)
  {
    if (value == null) return "";
    if (value instanceof Double || value instanceof Float)
    {
      return formatNumber(((Number)value).doubleValue());
    }
    return value.toString();
  }

  /**
   * Format a share (0 to 1) as percent.
   */
  public static String formatPercent(double share)
  {
    return formatNumber(share * 100) + " %";
  }
}
