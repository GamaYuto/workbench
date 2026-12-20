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

import java.util.Collections;
import java.util.List;

import workbench.dbms.ibm.Db2SearchPath;
import workbench.dbms.postgres.PostgresUtil;
import workbench.dbms.redshift.RedshiftSearchPathHandler;

import workbench.util.CollectionUtil;

public interface DbSearchPath
{
  boolean isRealSearchPath();
  List<String> getSearchPath(WbConnection dbConn, String defaultSchema);

  DbSearchPath DEFAULT_HANDLER = new DbSearchPath()
  {
    @Override
    public List<String> getSearchPath(WbConnection dbConn, String defaultSchema)
    {
      if (defaultSchema == null && dbConn != null)
      {
        defaultSchema = dbConn.getCurrentSchema();
      }
      if (defaultSchema == null)
      {
        return Collections.emptyList();
      }
      String clean = dbConn == null ? QuoteHandler.STANDARD_HANDLER.removeQuotes(defaultSchema) : dbConn.getMetadata().adjustSchemaNameCase(defaultSchema);
      return Collections.singletonList(clean);
    }

    @Override
    public boolean isRealSearchPath()
    {
      return false;
    }
  };

  DbSearchPath PG_HANDLER = new DbSearchPath()
  {
    @Override
    public List<String> getSearchPath(WbConnection dbConn, String defaultSchema)
    {
      if (defaultSchema != null && dbConn != null)
      {
        return CollectionUtil.arrayList(dbConn.getMetadata().adjustSchemaNameCase(defaultSchema));
      }
      return PostgresUtil.getSearchPath(dbConn);
    }

    @Override
    public boolean isRealSearchPath()
    {
      return true;
    }
  };

  class Factory
  {
    public static DbSearchPath getSearchPathHandler(WbConnection con)
    {
      switch (DBID.fromConnection(con))
      {
        case Postgres:
        case Greenplum:
          return PG_HANDLER;
        case Redshift:
          return new RedshiftSearchPathHandler();
        case DB2_ISERIES:
          return new Db2SearchPath();
        default:
          return DEFAULT_HANDLER;
      }
    }
  }
}
