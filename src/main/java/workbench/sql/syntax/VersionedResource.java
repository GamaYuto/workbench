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

import workbench.db.DBID;

import workbench.util.VersionNumber;

public class VersionedResource
{
  private final DBID dbid;
  private final VersionNumber minVersion;
  private final String versionedFile;
  private final String baseFile;

  public VersionedResource(String dbid, VersionNumber minVersion, String basefile)
  {
    this.dbid = DBID.fromID(dbid);
    this.minVersion = minVersion;
    this.baseFile = basefile;
    this.versionedFile = this.dbid.getId() + buildVersionString(minVersion) + "." + basefile;
  }

  private String buildVersionString(VersionNumber minVersion)
  {
    String result = "_" + minVersion.getMajorVersion();
    if (minVersion.getMinorVersion() > 0)
    {
      result += "_" + minVersion.getMinorVersion();
    }
    return result;
  }

  public DBID getDbid()
  {
    return dbid;
  }

  public String getVersionedFilename()
  {
    return versionedFile;
  }

  public String getBasefilename()
  {
    return baseFile;
  }

  public boolean matchesDBMS(String dbms, VersionNumber currentVersion)
  {
    DBID id = DBID.fromID(dbms);
    if (!forDBMS(id)) return false;
    if (currentVersion == null || this.minVersion == null) return false;
    return currentVersion.isNewerOrEqual(minVersion);
  }

  public VersionNumber getMinVersion()
  {
    return minVersion;
  }

  public boolean forDBMS(DBID id)
  {
    if (id == null || this.dbid == null) return false;
    return id.equals(this.dbid);
  }

  @Override
  public String toString()
  {
    return baseFile + "=" + dbid + " >= " + minVersion;
  }
}
