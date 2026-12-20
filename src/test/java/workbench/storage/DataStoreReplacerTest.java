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

import java.util.ArrayList;
import java.util.List;

import workbench.WbTestCase;

import workbench.db.ColumnIdentifier;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;


public class DataStoreReplacerTest
  extends WbTestCase
{

  public DataStoreReplacerTest()
  {
    super("DataStoreReplacerTest");
  }

  @Test
  public void testReplaceSelection()
  {
    try
    {
      String[] cols = new String[] { "firstname", "lastname", "numeric" };
      int[] types = new int[] { java.sql.Types.VARCHAR, java.sql.Types.VARCHAR, java.sql.Types.INTEGER };

      DataStore ds = new DataStore(cols, types);
      for (int i = 0; i < 20; i++)
      {
        ds.addRowValues("First" + i, "Last" + i, i);
      }
      int[] selected = new int[] { 0,1,2 };
      DataStoreReplacer replacer = new DataStoreReplacer(ds);
      replacer.setSelectedRows(selected);
      Position pos = replacer.find("2", true, true, false);
      assertEquals(new Position(2,2), pos);

      pos = replacer.find("5", true, true, false);
      assertEquals(Position.NO_POSITION, pos);

      int replaced = replacer.replaceAll("First", "Other", selected, true, false, false);
      assertEquals(3, replaced);

      Object value = ds.getValue(0, 0);
      assertEquals("Other0", value);

      value = ds.getValue(6, 0);
      assertEquals("First6", value);
    }
    catch (Exception e)
    {
      e.printStackTrace();
      fail(e.getMessage());
    }
  }

  @Test
  public void testReplaceInColumns()
    throws Exception
  {
      String[] cols = new String[] { "firstname", "lastname", "id" };
      int[] types = new int[] { java.sql.Types.VARCHAR, java.sql.Types.VARCHAR, java.sql.Types.INTEGER };

      DataStore ds = new DataStore(cols, types);
      ds.addRowValues("Arthur", "Dent", 5);
      ds.addRowValues("Zaphod", "Beeblebrox", 12);
      ds.addRowValues("Mary", "Moviestar", 23);
      ds.addRowValues("Mary", "Poppins", 42);

      DataStoreReplacer replacer = new DataStoreReplacer(ds);
      List<ColumnIdentifier> columns = new ArrayList<>();
      columns.add(ds.getColumn("firstname"));
      replacer.setColumns(columns);
      int replaced = replacer.replaceAll("Mary", "Yram", null, true, false, false);
      assertEquals(2, replaced);
      replaced = replacer.replaceAll("Dent", "Clarke", null, true, false, false);
      assertEquals(0, replaced);
  }

  @Test
  public void testReplace()
    throws Exception
  {
    String[] cols = new String[] { "firstname", "lastname", "numeric" };
    int[] types = new int[] { java.sql.Types.VARCHAR, java.sql.Types.VARCHAR, java.sql.Types.INTEGER };

    DataStore ds = new DataStore(cols, types);
    ds.addRowValues("Arthur", "Dent", 5);
    ds.addRowValues("Zaphod", "Beeblebrox", 12);
    int mary1Row = ds.addRowValues("Mary", "Moviestar", 23);
    int mary2Row = ds.addRowValues("Mary", "Poppins", 42);

    DataStoreReplacer replacer = new DataStoreReplacer(ds);
    int replaced = replacer.replaceAll("Mary", "Yram", null, true, false, false);
    assertEquals(2, replaced);

    String value = ds.getValueAsString(mary1Row, 0);
    assertEquals("Yram", value);

    try
    {
      replacer.replaceAll("42", "gaga", null, false, true, false);
      fail("No ConverterException thrown");
    }
    catch (Exception e)
    {
    }

    value = ds.getValueAsString(mary2Row, 2);
    assertEquals("42", value);

    replacer.replaceAll("42", "24", null, false, true, false);
    value = ds.getValueAsString(mary2Row, 2);
    assertEquals("24", value);
  }

  @Test
  public void testFind()
  {
    String[] cols = new String[] { "firstname", "lastname", "numeric" };
    int[] types = new int[] { java.sql.Types.VARCHAR, java.sql.Types.VARCHAR, java.sql.Types.INTEGER };

    DataStore ds = new DataStore(cols, types);

    ds.addRowValues("Arthur", "Dent", 5);
    ds.addRowValues("Zaphod", "Beeblebrox", 12);
    int mary1Row = ds.addRowValues("Mary", "Moviestar", 23);
    int mary2Row = ds.addRowValues("Mary", "Poppins", 42);

    DataStoreReplacer instance = new DataStoreReplacer(ds);

    Position expResult = new Position(0,1);
    Position result = instance.find("dent", true, false, false);
    assertEquals(expResult, result);


    result = instance.find("gaga", true, false, false);
    assertEquals(Position.NO_POSITION, result);


    result = instance.find("Mary", false, false, false);
    assertEquals(new Position(mary1Row, 0), result);

    result = instance.findNext();
    assertEquals(new Position(mary2Row, 0), result);

    result = instance.find("12", true, false, false);
    assertEquals(new Position(1,2), result);

    result = instance.find("M[a|o]", true, false, true);
    assertEquals(new Position(2,0), result);
    result = instance.findNext();
    assertEquals(new Position(2,1), result);
    result = instance.findNext();
    assertEquals(new Position(3,0), result);
    result = instance.findNext();
    assertEquals(Position.NO_POSITION, result);

    result = instance.find("[1|4]2", true, false, true);
    assertEquals(new Position(1,2), result);
    result = instance.findNext();
    assertEquals(new Position(mary2Row,2), result);
    result = instance.findNext();
    assertEquals(Position.NO_POSITION, result);
  }


}
