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
package workbench.dbms.sqlanywhere;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.db.ColumnIdentifier;
import workbench.db.DbMetadata;
import workbench.db.DbObject;
import workbench.db.JdbcUtils;
import workbench.db.ObjectListDataStore;
import workbench.db.ObjectListExtender;
import workbench.db.WbConnection;

import workbench.storage.DataStore;

import workbench.util.SqlUtil;
import workbench.util.StringUtil;

/**
 * An object list extender to read mutex (semaphore) definitions from SAP SQL Anywhere.
 */
public class SqlAnywhereMutexReader
  implements ObjectListExtender

{
  @Override
  public boolean handlesType(String type)
  {
    return SqlAnywhereMutex.MUTEX_TYPE.equalsIgnoreCase(type);
  }

  @Override
  public List<String> supportedTypes()
  {
    return List.of(SqlAnywhereMutex.MUTEX_TYPE);
  }

  @Override
  public boolean isDerivedType()
  {
    return false;
  }

  @Override
  public DataStore getObjectDetails(WbConnection con, DbObject object)
  {
    throw new UnsupportedOperationException("Not supported yet.");
  }

  @Override
  public SqlAnywhereMutex getObjectDefinition(WbConnection con, DbObject name)
  {
    if (con == null || name == null) return null;
    List<SqlAnywhereMutex> mutexes = readMutexes(con, name.getSchema(), name.getObjectName());
    if (mutexes.size() == 1)
    {
      return mutexes.get(0);
    }
    return null;
  }

  @Override
  public String getObjectSource(WbConnection con, DbObject object)
  {
    if (object instanceof SqlAnywhereMutex mtx)
    {
      return mtx.buildSource(con);
    }

    SqlAnywhereMutex mutex = getObjectDefinition(con, object);
    if (mutex != null)
    {
      return mutex.buildSource(con);
    }
    return null;
  }

  @Override
  public List<ColumnIdentifier> getColumns(WbConnection con, DbObject object)
  {
    return null;
  }

  @Override
  public boolean hasColumns()
  {
    return false;
  }

  @Override
  public boolean extendObjectList(WbConnection con, ObjectListDataStore result, String aCatalog, String aSchema, String objects, String[] requestedTypes)
  {
    if (!DbMetadata.typeIncluded(SqlAnywhereMutex.MUTEX_TYPE, requestedTypes)) return false;
    List<SqlAnywhereMutex> mutexes = readMutexes(con, aSchema, objects);
    result.addObjects(mutexes);
    return mutexes.size() > 0;
  }

  private List<SqlAnywhereMutex> readMutexes(WbConnection dbConnection, String schema, String objectName)
  {
    String query =
      """
      select db_name() as mutex_catalog,
             sem.name as mutex_name,
             usr.user_name as mutex_schema,
             sem.scope
      from sys.sysmutexsemaphore sem
        join sys.sysuser usr on usr.user_id = sem.owner""";

    long start = System.currentTimeMillis();
    boolean whereAdded = false;
    if (StringUtil.isNotBlank(schema))
    {
      query += "  \nWHERE usr.user_name like " + SqlUtil.quoteLiteral(schema);
      whereAdded = true;
    }

    if (StringUtil.isNotBlank(objectName))
    {
      if (whereAdded)
      {
        query += "\n  AND ";
      }
      else
      {
        query += "\nWHERE ";
      }
      query += " sem.name like " + SqlUtil.quoteLiteral(objectName);
    }

    query += "\norder by usr.user_name, sem.name";
    final CallerInfo ci = new CallerInfo(){};

    List<SqlAnywhereMutex> mutexes = new ArrayList<>();

    LogMgr.logMetadataSql(ci, "mutexes", query);
    Statement stmt = null;
    ResultSet rs = null;
    try
    {
      stmt = dbConnection.createStatementForQuery();
      rs = stmt.executeQuery(query);
      while (rs.next())
      {
        String catalog = rs.getString("mutex_catalog");
        String mutexSchema = rs.getString("mutex_schema");
        String mutexName = rs.getString("mutex_name");
        String scope = rs.getString("scope");
        SqlAnywhereMutex mutex = new SqlAnywhereMutex(catalog, mutexSchema, mutexName );
        mutex.setScope(scope);
        mutexes.add(mutex);
      }
      long duration = System.currentTimeMillis() - start;
      LogMgr.logInfo(ci, "Retrieving " + mutexes.size() + " mutexes took " + duration + "ms");
    }
    catch (SQLException e)
    {
      LogMgr.logMetadataError(ci, e, "mutexes", query);
    }
    finally
    {
      JdbcUtils.closeAll(rs, stmt);
    }
    return mutexes;
  }

}
