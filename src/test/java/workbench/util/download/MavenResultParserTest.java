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
package workbench.util.download;

import java.io.File;
import java.util.List;

import workbench.TestUtil;

import workbench.util.FileUtil;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class MavenResultParserTest
{
  @Test
  public void testParse()
    throws Exception
  {
    File result = TestUtil.getResourceFile(this, "pg-result.xml");
    String xml = FileUtil.readFile(result, "UTF-8");
    MavenResultParser parser = new MavenResultParser(xml);
    List<MavenArtefact> artefacts = parser.getResult();
    assertEquals(3, artefacts.size());
  }

}
