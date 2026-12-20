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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class PlanFormatTest
{
  @Test
  public void testFormatNumber()
  {
    assertEquals("0", PlanFormat.formatNumber(0));
    assertEquals("12", PlanFormat.formatNumber(12.0));
    assertEquals("12.5", PlanFormat.formatNumber(12.5));
    assertEquals("0.123", PlanFormat.formatNumber(0.1234));
    assertEquals("0.124", PlanFormat.formatNumber(0.1236));
    assertEquals("1000", PlanFormat.formatNumber(1000.0));
    assertEquals("1200000", PlanFormat.formatNumber(1.2e6));
    assertEquals("-3.5", PlanFormat.formatNumber(-3.5));
    assertEquals("NaN", PlanFormat.formatNumber(Double.NaN));
  }

  @Test
  public void testFormatValue()
  {
    assertEquals("", PlanFormat.formatValue(null));
    assertEquals("abc", PlanFormat.formatValue("abc"));
    assertEquals("10", PlanFormat.formatValue(10L));
    assertEquals("true", PlanFormat.formatValue(Boolean.TRUE));
    assertEquals("2.5", PlanFormat.formatValue(2.5d));
  }

  @Test
  public void testFormatPercent()
  {
    assertEquals("75 %", PlanFormat.formatPercent(0.75));
    assertEquals("0 %", PlanFormat.formatPercent(0));
    assertEquals("12.346 %", PlanFormat.formatPercent(0.123456));
  }
}
