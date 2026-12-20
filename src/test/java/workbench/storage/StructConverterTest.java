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

import java.sql.SQLException;
import java.sql.Struct;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class StructConverterTest
{

  private final String timestampValue = "1980-01-02 03:04:05";
  private final String dateValue = "2010-09-08";
  private final String timeValue = "14:15:16";

  @Test
  public void testStructDisplay()
    throws Exception
  {
    final Struct embedded = new Struct() {
      @Override
      public String getSQLTypeName()
        throws SQLException
      {
        return "NESTED_TYPE";
      }

      @Override
      public Object[] getAttributes()
        throws SQLException
      {
        return new Object[] {42, "Test", java.sql.Date.valueOf(dateValue) };
      }

      @Override
      public Object[] getAttributes(Map<String, Class<?>> map)
        throws SQLException
      {
        throw new UnsupportedOperationException("Not supported yet.");
      }
    };

    Struct data = new Struct() {
      @Override
      public String getSQLTypeName()
        throws SQLException
      {
        return "SOME_TYPE";
      }

      @Override
      public Object[] getAttributes()
        throws SQLException
      {
        return new Object[] {"Arthur", "Dent", java.sql.Timestamp.valueOf(timestampValue), java.sql.Time.valueOf(timeValue), embedded };
      }

      @Override
      public Object[] getAttributes(Map<String, Class<?>> map)
        throws SQLException
      {
        throw new UnsupportedOperationException("Not supported yet.");
      }
    };

    String display = StructConverter.getInstance().getStructDisplay(data, false);
    String nestedExpected = "NESTED_TYPE(42, 'Test', DATE '"  + dateValue + "')";
    String expected = "SOME_TYPE('Arthur', 'Dent', TIMESTAMP '" + timestampValue + "', TIME '" + timeValue + "', " + nestedExpected + ")";
    assertEquals(expected, display);
  }

}
