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

import java.io.File;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.*;

public class FileDialogUtilTest
{

  @Test
  public void testReplacePlaceholderWindows()
  {
    assumeTrue(PlatformHelper.isWindows());

    WbFile f1 = new WbFile("c:\\workbench\\conf\\one.wksp");
    File conf = new File("c:\\workbench\\conf");

    String replaced = FileDialogUtil.getPathWithPlaceholder(f1, conf, "%ConfigDir%");
    assertEquals("%ConfigDir%/one.wksp", replaced);

    WbFile f2 = new WbFile("C:\\data\\stuff\\secret.txt");

    String replaced2 = FileDialogUtil.getPathWithPlaceholder(f2, conf, "%ConfigDir%");
    assertEquals(f2.getAbsolutePath(), replaced2);
  }

  @Test
  public void testReplacePlaceholderLinux()
  {
    assumeTrue(PlatformHelper.isLinux());

    WbFile f1 = new WbFile("/home/workbench/conf/one.wksp");
    File conf = new File("/home/workbench/conf");

    String replaced = FileDialogUtil.getPathWithPlaceholder(f1, conf, "%ConfigDir%");
    assertEquals("%ConfigDir%/one.wksp", replaced);

    WbFile f2 = new WbFile("/home/workbench/stuff/secret.txt");

    String replaced2 = FileDialogUtil.getPathWithPlaceholder(f2, conf, "%ConfigDir%");
    assertEquals(f2.getAbsolutePath(), replaced2);
  }

}
