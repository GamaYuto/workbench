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
package workbench.dbms.duckdb;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.db.ColumnIdentifier;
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

public class DuckDbTypeReader
  implements ObjectListExtender
{

  // Getting the definition of a UNION or STRUCT seems impossible
  // so we only retrieve type aliases
  private final String baseSQL =
    """
    -- SQL Workbench/J
    select database_name, schema_name, type_name, logical_type, comment
    from duckdb_types()
    where not internal
      and logical_type not in ('ENUM', 'STRUCT', 'UNION')
    """;

  @Override
  public List<String> supportedTypes()
  {
    return CollectionUtil.arrayList("TYPE");
  }

  @Override
  public boolean isDerivedType()
  {
    return false;
  }

  @Override
  public boolean handlesType(String type)
  {
    return "TYPE".equalsIgnoreCase(type);
  }

  @Override
  public DataStore getObjectDetails(WbConnection con, DbObject object)
  {
    return null;
  }

  @Override
  public DbTypeAlias getObjectDefinition(WbConnection con, DbObject name)
  {
    List<DbTypeAlias> types = getTypes(con, name.getSchema(), name.getObjectName());
    if (types.size() == 1)
    {
      return types.get(0);
    }
    return null;
  }

  @Override
  public String getObjectSource(WbConnection con, DbObject object)
  {
    DbTypeAlias type = null;
    if (object instanceof DbTypeAlias alias && alias.getSource() != null)
    {
      type = alias;
    }
    else
    {
      type = getObjectDefinition(con, object);
    }
    if (type == null) return null;

    String name = type.getObjectExpression(con);
    String source = "CREATE TYPE " + name + " AS " + type.getDataTypeName() + ";";
    if (StringUtil.isNotBlank(type.getComment()))
    {
      source += "\nCOMMENT ON " + name + " IS " + SqlUtil.quoteLiteral(type.getComment()) + ";";
    }
    return source;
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
  public boolean extendObjectList(WbConnection con, ObjectListDataStore result, String catalogPattern, String schemaPattern, String namePattern, String[] requestedTypes)
  {
    List<DbTypeAlias> types = getTypes(con, schemaPattern, namePattern);
    result.addObjects(types);
    return types.size() > 0;
  }

  public List<DbTypeAlias> getTypes(WbConnection con, String schemaPattern, String objectPattern)
  {
    List<DbTypeAlias> result = new ArrayList<>();
    ResultSet rs = null;
    Statement stmt = null;
    StringBuilder select = new StringBuilder(baseSQL);
    SqlUtil.appendAndCondition(select, "schema_name", schemaPattern, con);
    SqlUtil.appendAndCondition(select, "type_name", objectPattern, con);

    LogMgr.logMetadataSql(new CallerInfo(){}, "types", select);

    try
    {
      stmt = con.createStatementForQuery();
      rs = stmt.executeQuery(select.toString());
      while (rs.next())
      {
        //database_name, schema_name, type_name, comment
        String db = rs.getString("database_name");
        String schema = rs.getString("schema_name");
        String name = rs.getString("type_name");
        String remarks = rs.getString("comment");
        String logicalType = rs.getString("logical_type");
        DbTypeAlias alias = new DbTypeAlias(schema, name);
        alias.setDataTypeName(logicalType);
        alias.setComment(remarks);
        result.add(alias);
      }
    }
    catch (SQLException ex)
    {
      LogMgr.logMetadataError(new CallerInfo(){}, ex, "types", select);
    }
    finally
    {
      JdbcUtils.close(rs, stmt);
    }
    return result;
  }
}
