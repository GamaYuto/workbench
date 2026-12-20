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

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.util.StringUtil;
import workbench.util.VersionNumber;
import workbench.util.WbProperties;

/**
 * Reads the information about versioned syntax resources.
 *
 * This is taken from the file db-index.txt that needs to be present
 * in the resource directory.
 *
 */
public class ResourceIndexReader
{

  public List<VersionedResource> readVersionedResourceList()
  {
    List<VersionedResource> result = new ArrayList<>();
    InputStream s = getClass().getResourceAsStream("db-index.txt");
    if (s == null)
    {
      LogMgr.logError(new CallerInfo(){}, "db-index.txt not found!", null);
      return result;
    }
    try (BufferedReader in = new BufferedReader(new InputStreamReader(s));)
    {
      WbProperties props = new WbProperties(0);
      props.loadFromReader(in);
      for (String baseName : props.getKeys())
      {
        String dbmsInfo = props.getProperty(baseName);
        List<String> dbs = StringUtil.stringToList(dbmsInfo, ",", true, true, false, false);
        for (String id : dbs)
        {
          String[] elements = id.split("-");
          if (elements.length == 2)
          {
            String dbid = elements[0];
            VersionNumber minVersion = new VersionNumber(elements[1]);
            VersionedResource res = new VersionedResource(dbid, minVersion, baseName);
            result.add(res);
          }
          else
          {
            LogMgr.logWarning(new CallerInfo(){}, "Invalid entry in db-index.txt ignored: " + baseName + "=" + id);
          }
        }
      }
    }
    catch (Exception ex)
    {
      LogMgr.logError(new CallerInfo(){}, "Error when reading db-index.txt", ex);
    }
    return result;
  }

}
