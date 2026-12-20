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

import workbench.WbTestCase;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class DataStoreWriterTest
  extends WbTestCase
{
  public DataStoreWriterTest()
  {
    super("DataStoreWriterTest");
  }

  @Test
  public void testWriter()
    throws Exception
  {
    DataStoreWriter writer = new DataStoreWriter("output");

    String output =
      """
      first line
      second line
      third line""";

    char[] cbuf = output.toCharArray();

    writer.write(cbuf, 0, cbuf.length);
    writer.flush();
    DataStore ds = writer.getResult();
    assertNotNull(ds);
//    DataStorePrinter printer = new DataStorePrinter(ds);
//    printer.printTo(System.out);

    assertEquals(3, ds.getRowCount());
    assertEquals("first line", ds.getValueAsString(0, 0));
    assertEquals("second line", ds.getValueAsString(1, 0));
    assertEquals("third line", ds.getValueAsString(2, 0));

    writer.reset();
    writer.write(cbuf, 0, 20);
    writer.write(cbuf, 20, cbuf.length);
    writer.flush();

    ds = writer.getResult();

    assertNotNull(ds);
//    DataStorePrinter printer = new DataStorePrinter(ds);
//    printer.printTo(System.out);

    assertEquals(3, ds.getRowCount());
    assertEquals("first line", ds.getValueAsString(0, 0));
    assertEquals("second line", ds.getValueAsString(1, 0));
    assertEquals("third line", ds.getValueAsString(2, 0));
  }


}
