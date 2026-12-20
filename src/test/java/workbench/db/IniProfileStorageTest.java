/*
 * This file is part of SQL Workbench/J, https://www.sql-workbench.eu
 *
 * Copyright 2002-2026 Thomas Kellerer.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * You may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */
package workbench.db;


import java.io.File;
import java.io.PrintWriter;
import java.util.List;

import workbench.TestUtil;

import workbench.util.EncodingUtil;
import workbench.util.WbFile;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class IniProfileStorageTest
{

  private final TestUtil testUtil = new TestUtil("profilestorage");

  @BeforeEach
  public void init()
    throws Exception
  {
    testUtil.emptyBaseDirectory();
  }
  
  @AfterEach
  public void cleanup()
    throws Exception
  {
    testUtil.emptyBaseDirectory();
  }

  @Test
  public void testUTF8Bom()
    throws Exception
  {
    WbFile f = new WbFile(File.createTempFile("wb-profiles", ".properties"));
    String bom = "\uFEFF";
    try (PrintWriter writer = new PrintWriter(EncodingUtil.createWriter(f, "UTF-8", false)))
    {
      writer.print(bom);
      writer.println("profile.1.name=p1");
      writer.println("profile.1.autocommmit=false");
      writer.println("profile.1.driverclass=org.postgresql.Driver");
      writer.println("profile.1.drivername=Postgres");
      writer.println("profile.1.group=Default group");
      writer.println("profile.1.store.pwd=false");
      writer.println("profile.1.url=jdbc:postgresql://localhost/workbench");
      writer.println("profile.1.username=zaphod");
    }

    IniProfileStorage storage = new IniProfileStorage();
    List<ConnectionProfile> profiles = storage.readProfiles(f);
    assertEquals(1, profiles.size());
    assertEquals("p1", profiles.get(0).getName());
    assertEquals("zaphod", profiles.get(0).getUsername());
  }

}
