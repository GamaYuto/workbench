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
import java.util.List;

import workbench.util.WbFile;

public interface ProfileStorage
{
  List<ConnectionProfile> readProfiles(WbFile file);
  void saveProfiles(List<ConnectionProfile> profiles, WbFile file)
    throws IOException;

  public static class Factory
  {
    public static ProfileStorage getStorageHandler(WbFile storage)
    {
      ProfileStorage reader = null;
      String extension = storage.getExtension();
      if (IniProfileStorage.EXTENSION.equalsIgnoreCase(extension))
      {
        reader = new IniProfileStorage();
      }
      else
      {
        reader = new XmlProfileStorage();
      }
      return reader;
    }
  }
}
