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
package workbench.db.importer;

import java.io.BufferedReader;
import java.io.File;
import java.io.PrintWriter;

import workbench.TestUtil;
import workbench.WbTestCase;

import workbench.util.ZipOutputFactory;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;;

public class ImportFileHandlerTest
  extends WbTestCase
{

  public ImportFileHandlerTest()
  {
    super("ImportFileHandlerTest");
  }

  @Test
  public void testHandler()
    throws Exception
  {
    TestUtil util = new TestUtil("outputFactoryTest");
    File importFile  = new File(util.getBaseDir(), "datafile.txt");

    File archive = new File(util.getBaseDir(), "archive.zip");
    ZipOutputFactory zout = new ZipOutputFactory(archive);
    String firstline;
    try (PrintWriter out = new PrintWriter(zout.createWriter(importFile, "UTF-8")))
    {
      firstline = "nr\tfirstname\tlastname";
      out.println(firstline);
      out.print(Integer.toString(1));
      out.print('\t');
      out.println("First\t\"Last");
      out.println("name\"");
    }
    zout.done();

    ImportFileHandler handler = new ImportFileHandler();
    handler.setMainFile(archive, "UTF-8");
    assertTrue(handler.isZip());

    BufferedReader br = handler.getMainFileReader();
    String line = br.readLine();

    assertEquals(firstline, line);

    handler.done();
    handler.setMainFile(archive, "UTF-8");
    handler.done();
    if (!archive.delete())
    {
      fail("Could not delete archive!");
    }
  }

}
