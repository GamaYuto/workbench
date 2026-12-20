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
package workbench.sql.syntax;

import java.util.List;

import workbench.db.DBID;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ResourceIndexReaderTest
{

  @Test
  public void testReadVersionedResourceList()
  {
    ResourceIndexReader reader = new ResourceIndexReader();
    List<VersionedResource> resources = reader.readVersionedResourceList();
    assertEquals(2, resources.size());
    for (VersionedResource res : resources)
    {
      assertNotNull(res.getMinVersion());
      assertNotEquals(DBID.Unknown, res.getDbid());
      assertNotNull(res.getBasefilename());
      assertTrue(res.getVersionedFilename().startsWith(res.getDbid().getId()));
      assertTrue(res.getVersionedFilename().endsWith(res.getBasefilename()));
    }
  }

}
