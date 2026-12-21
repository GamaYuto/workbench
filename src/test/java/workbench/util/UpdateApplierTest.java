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

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

public class UpdateApplierTest
{
  @TempDir
  Path tmp;

  private void write(Path base, String name, String content)
    throws Exception
  {
    Path file = base.resolve(name);
    Files.createDirectories(file.getParent());
    Files.write(file, content.getBytes(StandardCharsets.UTF_8));
  }

  private String read(Path base, String name)
    throws Exception
  {
    return Files.readString(base.resolve(name), StandardCharsets.UTF_8);
  }

  @Test
  public void testCopiesNewAndChangedFiles()
    throws Exception
  {
    Path staging = tmp.resolve("new");
    Path install = tmp.resolve("install");
    Path backup = tmp.resolve("backup");

    write(install, "sqlworkbench.jar", "old jar");
    write(install, "lib/same.jar", "same");
    write(install, "lib/old.jar", "old lib");
    write(install, "workbench.settings", "my settings");

    write(staging, "sqlworkbench.jar", "new jar");
    write(staging, "lib/same.jar", "same");
    write(staging, "lib/old.jar", "new lib");
    write(staging, "lib/added.jar", "added");
    write(staging, "README.md", "readme");

    List<String> log = new ArrayList<>();
    assertTrue(UpdateApplier.apply(staging, install, backup, log::add));

    assertEquals("new jar", read(install, "sqlworkbench.jar"));
    assertEquals("same", read(install, "lib/same.jar"));
    assertEquals("new lib", read(install, "lib/old.jar"));
    assertEquals("added", read(install, "lib/added.jar"));
    assertEquals("readme", read(install, "README.md"));
    // files that are not part of the new version are not touched
    assertEquals("my settings", read(install, "workbench.settings"));
    // no temporary files are left
    try (var files = Files.walk(install))
    {
      assertTrue(files.noneMatch(p -> p.getFileName().toString().endsWith(".update-tmp")));
    }
    // the replaced files are in the backup, the identical one is not
    assertEquals("old jar", read(backup, "sqlworkbench.jar"));
    assertFalse(Files.exists(backup.resolve("lib/same.jar")));
  }

  @Test
  public void testGoesBackWhenSomethingFails()
    throws Exception
  {
    Path staging = tmp.resolve("new");
    Path install = tmp.resolve("install");
    Path backup = tmp.resolve("backup");

    write(install, "a.jar", "old a");
    // "b" is a file in the installation, but the new version needs a folder "b"
    write(install, "b", "a file");

    write(staging, "a.jar", "new a");
    write(staging, "b/c.jar", "new c");
    write(staging, "z.jar", "never copied");

    List<String> log = new ArrayList<>();
    assertFalse(UpdateApplier.apply(staging, install, backup, log::add));

    assertEquals("old a", read(install, "a.jar"));
    assertEquals("a file", read(install, "b"));
    assertFalse(Files.exists(install.resolve("z.jar")));
    assertTrue(log.stream().anyMatch(l -> l.contains("failed")));
  }

  @Test
  public void testNewFileIsRemovedWhenSomethingFails()
    throws Exception
  {
    Path staging = tmp.resolve("new");
    Path install = tmp.resolve("install");
    Path backup = tmp.resolve("backup");

    write(install, "x", "a file");
    write(staging, "a.jar", "new file");
    write(staging, "x/y.jar", "needs a folder x");

    assertFalse(UpdateApplier.apply(staging, install, backup, s -> {}));
    assertFalse(Files.exists(install.resolve("a.jar")));
    assertEquals("a file", read(install, "x"));
  }

  @Test
  public void testDeleteQuietly()
    throws Exception
  {
    write(tmp, "d/e/f.txt", "x");
    UpdateApplier.deleteQuietly(tmp.resolve("d"));
    assertFalse(Files.exists(tmp.resolve("d")));
    // a folder that does not exist is no problem
    UpdateApplier.deleteQuietly(tmp.resolve("nothing"));
  }
}
