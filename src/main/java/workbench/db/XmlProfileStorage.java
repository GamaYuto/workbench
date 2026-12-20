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
package workbench.db;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.util.WbFile;
import workbench.util.WbPersistence;


public class XmlProfileStorage
  implements ProfileStorage
{
  public static final String DEFAULT_FILE_NAME = "WbProfiles.xml";

  @Override
  public List<ConnectionProfile> readProfiles(WbFile storage)
  {
    final CallerInfo ci = new CallerInfo(){};
    final String logName = storage.getFullpathForLogging();
    Object result = null;
    try
    {
      LogMgr.logDebug(ci, "Loading connection profiles from " + logName);
      WbPersistence reader = new WbPersistence(storage.getFullPath());
      result = reader.readObject();
    }
    catch (Throwable e)
    {
      LogMgr.logError(ci, "Error when reading connection profiles from " + logName, e);
      result = null;
    }

    List<ConnectionProfile> profiles = new ArrayList<>();

    if (result instanceof Collection loaded)
    {
      int noProfileCount = 0;
      for (Object item : loaded)
      {
        if (item instanceof ConnectionProfile prof)
        {
          profiles.add(prof);
        }
        else
        {
          noProfileCount ++;
        }
      }

      if (noProfileCount == loaded.size())
      {
        LogMgr.logWarning(ci, "No connection profiles found in " + logName);
      }
    }
    else if (result instanceof Object[] l)
    {
      // This is to support the very first version of the profile storage
      // probably obsolete by know, but you never know...
      for (Object prof : l)
      {
        profiles.add((ConnectionProfile)prof);
      }
    }
    else
    {
      LogMgr.logWarning(ci, "Input file " + logName + " is not an XML profile storage");
    }

    LogMgr.logInfo(new CallerInfo(){}, "Loaded " + profiles.size() + " connection profiles from " + logName);
    return profiles;
  }

  @Override
  public void saveProfiles(List<ConnectionProfile> profiles, WbFile storage)
    throws IOException
  {
    long start = System.currentTimeMillis();
    WbPersistence writer = new WbPersistence(storage.getFullPath());
    writer.writeObject(profiles);
    long duration = System.currentTimeMillis() - start;
    LogMgr.logDebug(new CallerInfo(){}, "Saved " + profiles.size() + " profiles to " + storage + " in " + duration + "ms");
  }

}
