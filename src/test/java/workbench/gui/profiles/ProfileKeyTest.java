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
package workbench.gui.profiles;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ProfileKeyTest
{

  @Test
  public void testCreate()
  {
    ProfileKey key = new ProfileKey(" { Group } / ProfileName ");
    assertEquals("Group", key.getGroupPath());
    assertEquals("ProfileName", key.getName());

    key = new ProfileKey("{Group}/ProfileName ");
    assertEquals("Group", key.getGroupPath());
    assertEquals("ProfileName", key.getName());

    key = new ProfileKey("{Group}/ProfileName ", (String)null);
    assertEquals("Group", key.getGroupPath());
    assertEquals("ProfileName", key.getName());

    // Allow group definition without a slash
    key = new ProfileKey("{Group}ProfileName ");
    assertEquals("Group", key.getGroupPath());
    assertEquals("ProfileName", key.getName());

    key = new ProfileKey("{One/Two/Three}ProfileName ");
    assertEquals(List.of("One", "Two", "Three"), key.getGroups());
    assertEquals("One/Two/Three", key.getGroupPath());
    assertEquals("ProfileName", key.getName());

    key = new ProfileKey("{One/Two/Three}ProfileName ", "");
    assertEquals(List.of("One", "Two", "Three"), key.getGroups());
    assertEquals("One/Two/Three", key.getGroupPath());
    assertEquals("ProfileName", key.getName());
  }

  @Test
  public void testNoBraces()
  {
    ProfileKey key = new ProfileKey(" SomeGroup /my connection");
    assertEquals("SomeGroup", key.getGroupPath());
    assertEquals("my connection", key.getName());

    key = new ProfileKey("{Some/Group}/my connection");
    assertEquals("Some/Group", key.getGroupPath());
    assertEquals("my connection", key.getName());
  }

  @Test
  public void testCompare()
  {
    ProfileKey key1 = new ProfileKey("Profile1");
    ProfileKey key2 = new ProfileKey("Profile1", List.of("Default Group"));
    assertEquals(key1, key2);

    key1 = new ProfileKey("Profile1");
    key2 = new ProfileKey("Profile1");
    assertEquals(key1, key2);

    key1 = new ProfileKey("{DefaultGroup}/Profile1");
    key2 = new ProfileKey("Profile1", List.of("Other Group"));
    assertNotSame(key1, key2);

    key1 = new ProfileKey("Profile1", List.of("Default Group"));
    key2 = new ProfileKey("Profile2", List.of("Default Group"));
    assertNotSame(key1, key2);

    key1 = new ProfileKey("Profile1", List.of("Default Group"));
    key2 = new ProfileKey("{ Default Group} / Profile1");
    assertEquals(key1, key2);


    key1 = new ProfileKey("TAD310DAT@c63d64b", Collections.emptyList());
    key2 = new ProfileKey("TAD310DAT@c63d64b", List.of("BG"));
    assertEquals(key1, key2);
  }

}
