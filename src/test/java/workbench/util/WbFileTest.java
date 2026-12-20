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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class WbFileTest
{

  @Test
  public void testGetFileName()
  {
    WbFile f = new WbFile("test.dat");
    assertEquals("test", f.getFileName());

    f = new WbFile("test.dat.zip");
    assertEquals("test.dat", f.getFileName());

    f = new WbFile("/temp/bla/test.zip");
    assertEquals("test", f.getFileName());
  }

  @Test
  public void testGetExtension()
  {
    WbFile f = new WbFile("test.dat");

    assertEquals("dat", f.getExtension());
    f = new WbFile("test.dat.zip");
    assertEquals("zip", f.getExtension());

    f = new WbFile("test.");
    assertEquals("", f.getExtension());

    f = new WbFile("c:/temp/bla/test.zip");
    assertEquals("zip", f.getExtension());
  }

}
