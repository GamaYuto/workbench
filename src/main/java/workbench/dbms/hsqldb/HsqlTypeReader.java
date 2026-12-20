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
package workbench.dbms.hsqldb;

import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.db.BaseObjectType;
import workbench.db.ColumnIdentifier;
import workbench.db.DbMetadata;
import workbench.db.DbObject;
import workbench.db.DbTypeAlias;
import workbench.db.JdbcUtils;
import workbench.db.ObjectListDataStore;
import workbench.db.ObjectListExtender;
import workbench.db.WbConnection;

import workbench.storage.DataStore;

import workbench.util.CollectionUtil;
import workbench.util.SqlUtil;
import workbench.util.StringUtil;

/**
 * An ObjectlistEnhancer to read TYPE definitions for HSQLDB.
 *
 */
public class HsqlTypeReader
  implements ObjectListExtender
{

  @Override
  public boolean extendObjectList(WbConnection con, ObjectListDataStore result,
                                  String catalog, String schemaPattern, String objectPattern, String[] requestedTypes)
  {
    if (!DbMetadata.typeIncluded("TYPE", requestedTypes)) return false;

    List<DbTypeAlias> types = getTypes(con, schemaPattern, objectPattern);
    if (types.isEmpty()) return false;

    for (BaseObjectType type : types)
    {
      result.addDbObject(type);
    }
    return true;
  }

  public List<DbTypeAlias> getTypes(WbConnection con, String schemaPattern, String objectPattern)
  {
    List<DbTypeAlias> result = new ArrayList<>();

    StringBuilder select = new StringBuilder(100);

    String baseSelect =
      "SELECT user_defined_type_catalog, user_defined_type_schema, user_defined_type_name, source_dtd_identifier \n" +
      "FROM information_schema.user_defined_types";

    select.append(baseSelect);
    boolean whereAdded = false;
    if (StringUtil.isNotBlank(schemaPattern))
    {
      select.append("\n WHERE ");
      SqlUtil.appendExpression(select, "user_defined_type_schema", schemaPattern, con);
      whereAdded = true;
    }

    if (StringUtil.isNotEmpty(objectPattern))
    {
      if (whereAdded)
      {
        select.append(" AND ");
      }
      else
      {
        select.append("\n WHERE ");
      }
      SqlUtil.appendExpression(select, "user_defined_type_name", objectPattern, con);
    }

    select.append("\n ORDER BY 2,3 ");

    LogMgr.logMetadataSql(new CallerInfo(){}, "object types", select);

    Statement stmt = null;
    ResultSet rs = null;
    try
    {
      stmt = con.createStatementForQuery();
      rs = stmt.executeQuery(select.toString());
      while (rs.next())
      {
        String catalog = rs.getString("user_defined_type_catalog");
        String schema = rs.getString("user_defined_type_schema");
        String name = rs.getString("user_defined_type_name");
        String datatype = rs.getString("source_dtd_identifier");
        DbTypeAlias type = new DbTypeAlias(schema, name);
        type.setCatalog(catalog);
        type.setDataTypeName(datatype);
        result.add(type);
      }
    }
    catch (Exception e)
    {
      LogMgr.logMetadataError(new CallerInfo(){}, e, "object types", select);
    }
    finally
    {
      JdbcUtils.closeAll(rs, stmt);
    }
    return result;
  }

  @Override
  public boolean isDerivedType()
  {
    return false;
  }

  @Override
  public List<String> supportedTypes()
  {
    return CollectionUtil.arrayList("TYPE");
  }

  @Override
  public boolean handlesType(String type)
  {
    return "TYPE".equalsIgnoreCase(type);
  }

  @Override
  public DataStore getObjectDetails(WbConnection con, DbObject object)
  {
    try
    {
      DbTypeAlias type = getObjectDefinition(con, object);
      if (type != null)
      {
        DataStore details = new DataStore(new String[] {"TYPE_NAME", "DATA_TYPE"}, new int[] { Types.VARCHAR, Types.VARCHAR } );
        details.addRow();
        details.setValue(0, 0, type.getObjectName());
        details.setValue(0, 1, type.getDataTypeName());
        return details;
      }
    }
    catch (Exception e)
    {
      LogMgr.logError(new CallerInfo(){}, "Cannot retrieve type columns", e);
    }
    return null;
  }

  @Override
  public DbTypeAlias getObjectDefinition(WbConnection con, DbObject name)
  {
    try
    {
      List<DbTypeAlias> types = getTypes(con, name.getSchema(), name.getObjectName());
      if (types.size() == 1)
      {
        return types.get(0);
      }
      return null;
    }
    catch (Exception e)
    {
      LogMgr.logError(new CallerInfo(){}, "Cannot retrieve type columns", e);
    }
    return null;
  }

  @Override
  public String getObjectSource(WbConnection con, DbObject object)
  {
    DbTypeAlias type = getObjectDefinition(con, object);
    if (type == null) return null;
    StringBuilder sql = new StringBuilder(100);
    sql.append("CREATE TYPE ");
    sql.append(type.getObjectName());
    sql.append(" AS ");
    sql.append(type.getDataTypeName());
    sql.append(";\n");
    return sql.toString();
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

}
