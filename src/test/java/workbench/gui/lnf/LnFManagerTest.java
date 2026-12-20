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
package workbench.gui.lnf;

import java.util.List;

import workbench.WbTestCase;
import workbench.resource.Settings;

import workbench.util.CollectionUtil;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class LnFManagerTest
  extends WbTestCase
{
  public LnFManagerTest()
  {
    super("LnFManagerTest");
  }

  @Test
  public void testSeparatorConvert()
  {
    LnFManager mgr = new LnFManager();

    LnFDefinition lnf = new LnFDefinition("Test", "someclass", CollectionUtil.arrayList("lib1.jar", "lib2.jar"));
    mgr.addDefinition(lnf);
    mgr.saveLookAndFeelDefinitions();

    Settings set = Settings.getInstance();
    int count = set.getIntProperty("workbench.lnf.count", -1);
    assertEquals(1, count);

    String libs = set.getProperty("workbench.lnf.0.classpath", null);
    assertNotNull(libs);
    assertTrue(libs.contains(LnFDefinition.LNF_PATH_SEPARATOR));

    List<LnFDefinition> lnflist = mgr.getAvailableLookAndFeels();
    LnFDefinition def = null;
    int realCount = 0;
    for (LnFDefinition l : lnflist)
    {
      if (!l.isBuiltIn())
      {
        def = l;
        realCount++;
      }
    }
    assertEquals(1, realCount);

    List<String> deflibs = def.getLibraries();
    assertEquals(2, deflibs.size());
  }

}
