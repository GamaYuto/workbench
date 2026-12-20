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
package workbench.sql.formatter;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;
import workbench.resource.Settings;

import workbench.db.WbConnection;

import workbench.util.VersionNumber;

public class SqlFormatterFactory
{

  public static SqlFormatter createFormatter(WbConnection conn)
  {
    return createFormatter(conn == null ? null : conn.getDbId(), conn == null ? null : conn.getDatabaseVersion());
  }

  public static SqlFormatter createFormatter(String dbId)
  {
    return createFormatter(dbId, null);
  }

  public static SqlFormatter createFormatter(String dbId, VersionNumber dbVersion)
  {
    SqlFormatter ext = getExternalFormatter(dbId);
    if (ext == null)
    {
      ext = getExternalFormatter(null);
    }
    if (ext != null)
    {
      return ext;
    }
    return new WbSqlFormatter(Settings.getInstance().getFormatterMaxSubselectLength(), dbId, dbVersion);
  }

  private static SqlFormatter getExternalFormatter(String dbId)
  {
    ExternalFormatter formatter = ExternalFormatter.getDefinition(dbId);
    if (formatter != null && formatter.isEnabled())
    {
      if (formatter.isUsable())
      {
        LogMgr.logInfo(new CallerInfo(){}, "Using external formatter: " + formatter.toString() + " for DBID: " + dbId);
        return formatter;
      }
      else if (!formatter.programExists())
      {
        LogMgr.logInfo(new CallerInfo(){}, "External formatter executetable: " + formatter.getProgram() + " not found! Formatter for " + dbId + " not used.");
      }
    }
    return null;
  }
}
