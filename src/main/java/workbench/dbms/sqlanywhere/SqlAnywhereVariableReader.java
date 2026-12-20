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

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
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

import workbench.util.StringUtil;

/**
 * An object list extender to read database variables from SAP SQL Anywhere.
 */
public class SqlAnywhereVariableReader
  implements ObjectListExtender
{
  public static final String VARIABLE_TYPE = "VARIABLE";

  @Override
  public List<String> supportedTypes()
  {
    return List.of(VARIABLE_TYPE);
  }

  @Override
  public boolean isDerivedType()
  {
    return false;
  }

  @Override
  public boolean handlesType(String type)
  {
    return StringUtil.equalStringIgnoreCase(type, VARIABLE_TYPE);
  }

  @Override
  public DataStore getObjectDetails(WbConnection con, DbObject object)
  {
    return null;
  }

  @Override
  public DbObject getObjectDefinition(WbConnection con, DbObject name)
  {
    List<SqlAnywhereVariable> vars = loadVariables(con, name.getSchema(), name.getObjectName());
    if (vars.size() > 0)
    {
      return vars.get(0);
    }
    return null;
  }

  @Override
  public String getObjectSource(WbConnection con, DbObject object)
  {
    return null;
  }

  @Override
  public List<ColumnIdentifier> getColumns(WbConnection con, DbObject object)
  {
    return Collections.emptyList();
  }

  @Override
  public boolean hasColumns()
  {
    return false;
  }

  @Override
  public boolean extendObjectList(WbConnection con, ObjectListDataStore result, String aCatalog, String schema, String name, String[] requestedTypes)
  {
    if (!DbMetadata.typeIncluded(VARIABLE_TYPE, requestedTypes)) return false;
    List<SqlAnywhereVariable> vars = loadVariables(con, schema, name);
    result.addObjects(vars);
    return vars.size() > 0;
  }

  private List<SqlAnywhereVariable> loadVariables(WbConnection dbConnection, String schema, String name)
  {
    long start = System.currentTimeMillis();
    String query =
      """
      select v.variable_name,
             v.base_type_str as type_name,
             v.initial_value_string as default_value,
             u.user_name
      from SYS.SYSDATABASEVARIABLE v
        join SYS.SYSUSER u on u.user_id = v.owner
      where u.user_name = ?""";

    if (name != null)
    {
      query += "\n  AND v.variable_name = ? ";
    }

    query += "\norder by v.variable_name";

    final CallerInfo ci = new CallerInfo(){};
    List<SqlAnywhereVariable> result = new ArrayList<>();
    LogMgr.logMetadataSql(ci, "database variable", query, schema, name);
    PreparedStatement pstmt = null;
    ResultSet rs = null;
    try
    {
      pstmt = dbConnection.getSqlConnection().prepareStatement(query);
      pstmt.setString(1, schema);
      if (name != null)
      {
        pstmt.setString(2, name);
      }
      rs = pstmt.executeQuery();
      while (rs.next())
      {
        String varName = rs.getString(1);
        String type = rs.getString(2);
        String defaultValue = rs.getString(3);
        String user = rs.getString(4);
        SqlAnywhereVariable var = new SqlAnywhereVariable(varName, type);
        var.setSchema(user);
        var.setDefaultValue(defaultValue);
        result.add(var);
      }
      long duration = System.currentTimeMillis() - start;
      LogMgr.logInfo(ci, "Retrieving database variables took " + duration + "ms");
    }
    catch (SQLException e)
    {
      LogMgr.logMetadataError(ci, e, "database variable", query, schema, name);
    }
    finally
    {
      JdbcUtils.closeAll(rs, pstmt);
    }
    return result;
  }
}
