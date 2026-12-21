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

public class WbVersionReaderTest
{

  @Test
  public void testAvailableUpdate()
  {
    VersionNumber current = new VersionNumber("96.8");
    VersionNumber dev = new VersionNumber("97.1");
    VersionNumber stable = new VersionNumber("97");

    WbVersionReader reader = new WbVersionReader(dev, stable);
    UpdateVersion upd = reader.getAvailableUpdate(current);
    assertEquals(UpdateVersion.devBuild, upd);
  }

  @Test
  public void testParseGitHubRelease()
  {
    String json = "{\"url\": \"https://api.github.com/repos/x/y/releases/1\", \"tag_name\": \"v1.2.3\", " +
                  "\"name\": \"SQL Workbench/J 1.2.3\", \"draft\": false, \"published_at\": \"2026-12-24T14:32:50Z\", \"assets\": []}";
    WbVersionReader reader = new WbVersionReader((VersionNumber)null, (VersionNumber)null);
    reader.parseLatestRelease(json);
    assertEquals(new VersionNumber(1, 2, 3), reader.getStableBuildNumber());
    assertEquals("2026-12-24", reader.getStableBuildDate());
    assertNull(reader.getDevBuildNumber());

    assertEquals(UpdateVersion.stable, reader.getAvailableUpdate(new VersionNumber("1.2.2")));
    assertEquals(UpdateVersion.none, reader.getAvailableUpdate(new VersionNumber("1.2.3")));
    assertEquals(UpdateVersion.none, reader.getAvailableUpdate(new VersionNumber("1.3.0")));
  }

  @Test
  public void testParseDownloadOfRelease()
  {
    String json = "{\"tag_name\": \"v1.2.3\", \"published_at\": \"2026-12-24T14:32:50Z\", \"assets\": [" +
                  "{\"name\": \"notes.txt\", \"size\": 10, \"browser_download_url\": \"https://github.com/x/y/releases/download/v1.2.3/notes.txt\"}," +
                  "{\"name\": \"sqlworkbench-1_2_3.zip\", \"size\": 111635908, \"digest\": \"sha256:ABCDEF0123\", " +
                  "\"browser_download_url\": \"https://github.com/x/y/releases/download/v1.2.3/sqlworkbench-1_2_3.zip\"}]}";
    WbVersionReader reader = new WbVersionReader((VersionNumber)null, (VersionNumber)null);
    reader.parseLatestRelease(json);
    assertEquals("https://github.com/x/y/releases/download/v1.2.3/sqlworkbench-1_2_3.zip", reader.getDownloadUrl());
    assertEquals(111635908L, reader.getDownloadSize());
    assertEquals("abcdef0123", reader.getDownloadSha256());
  }

  @Test
  public void testReleaseWithoutPackage()
  {
    WbVersionReader reader = new WbVersionReader((VersionNumber)null, (VersionNumber)null);
    reader.parseLatestRelease("{\"tag_name\": \"v1.2.3\", \"assets\": []}");
    assertNull(reader.getDownloadUrl());
    assertEquals(-1, reader.getDownloadSize());
    assertNull(reader.getDownloadSha256());

    // the package of the previous release is not kept
    reader.parseLatestRelease("{\"tag_name\": \"v1.2.3\"}");
    assertNull(reader.getDownloadUrl());
  }

  @Test
  public void testParseUnexpectedJson()
  {
    WbVersionReader reader = new WbVersionReader((VersionNumber)null, (VersionNumber)null);
    reader.parseLatestRelease("{\"message\": \"Not Found\"}");
    assertNull(reader.getStableBuildNumber());
    assertEquals(UpdateVersion.none, reader.getAvailableUpdate(new VersionNumber("1.2.2")));
  }
}
