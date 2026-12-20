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

import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Savepoint;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.db.ColumnIdentifier;
import workbench.db.DbMetadata;
import workbench.db.DbObject;
import workbench.db.EnumIdentifier;
import workbench.db.JdbcUtils;
import workbench.db.ObjectListDataStore;
import workbench.db.ObjectListExtender;
import workbench.db.WbConnection;

import workbench.storage.DataStore;

import workbench.util.CollectionUtil;
import workbench.util.SqlUtil;
import workbench.util.StringUtil;

import static workbench.db.EnumIdentifier.*;

public class DuckDbEnumReader
  implements ObjectListExtender
{
  private final String baseSQL =
    """
    -- SQL Workbench/J
    select database_name, schema_name, type_name, comment, labels
    from duckdb_types()
    where not internal
      and logical_type = 'ENUM'
    """;
  @Override
  public List<String> supportedTypes()
  {
    return Collections.singletonList(ENUM_TYPE);
  }

  @Override
  public boolean isDerivedType()
  {
    return false;
  }

  @Override
  public boolean handlesType(String type)
  {
    return ENUM_TYPE.equalsIgnoreCase(type);
  }

  @Override
  public DataStore getObjectDetails(WbConnection con, DbObject object)
  {
    EnumIdentifier id = getObjectDefinition(con, object);
    if (id == null) return null;

    String[] columns = new String[] { "ENUM", "VALUES", "REMARKS" };
    int[] types = new int[] { Types.VARCHAR, Types.VARCHAR, Types.VARCHAR };
    int[] sizes = new int[] { 20, 30, 30 };
    DataStore result = new DataStore(columns, types, sizes);
    result.addRow();
    result.setValue(0, 0, id.getObjectName());
    result.setValue(0, 1, StringUtil.listToString(id.getValues(), ','));
    result.setValue(0, 2, id.getComment());
    return result;
  }

  @Override
  public EnumIdentifier getObjectDefinition(WbConnection con, DbObject dbo)
  {
    List<EnumIdentifier> enums = getEnums(con, dbo.getSchema(), dbo.getObjectName());
    if (enums.isEmpty()) return null;
    return enums.get(0);
  }

  @Override
  public String getObjectSource(WbConnection con, DbObject object)
  {
    EnumIdentifier id;
    if (object instanceof EnumIdentifier en)
    {
      id = en;
    }
    else
    {
      id = getObjectDefinition(con, object);
    }
    String name = object.getObjectExpression(con);
    String values = id.getValues().stream().map(v -> SqlUtil.quoteLiteral(v)).collect(Collectors.joining(","));
    String result = "CREATE TYPE " + name + " AS ENUM (" + values + ");";
    if (StringUtil.isNotBlank(id.getComment()))
    {
      result += "\nCOMMENT ON TYPE " + name + " IS " + SqlUtil.quoteLiteral(id.getComment()) + ";\n";
    }
    return result;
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
  public boolean extendObjectList(WbConnection con, ObjectListDataStore result, String catalogTerm, String schemaTerm, String name, String[] requestedTypes)
  {
    if (!handlesType(requestedTypes)) return false;
    if (!DbMetadata.typeIncluded(ENUM_TYPE, requestedTypes)) return false;

    List<EnumIdentifier> enums = getEnums(con, schemaTerm, name);
    if (CollectionUtil.isEmpty(enums)) return false;
    result.addObjects(enums);
    return true;
  }

  public List<EnumIdentifier> getEnums(WbConnection con, String schemaPattern, String namePattern)
  {
    List<EnumIdentifier> result = new ArrayList<>();

    Statement stmt = null;
    ResultSet rs = null;
    Savepoint sp = null;

    String sql = baseSQL;
    if (schemaPattern != null)
    {
      sql += "\n  and schema_name like " + SqlUtil.quoteLiteral(schemaPattern);
    }
    if (namePattern != null)
    {
      sql += "\n  and type_name like " + SqlUtil.quoteLiteral(namePattern);
    }

    LogMgr.logMetadataSql(new CallerInfo(){}, "enum values", sql);
    try
    {
      sp = con.setSavepoint();
      stmt = con.createStatementForQuery();
      rs = stmt.executeQuery(sql);
      while (rs.next())
      {
        String cat = rs.getString("database_name");
        String schema = rs.getString("schema_name");
        String name = rs.getString("type_name");
        List<String> labels = parseLabels(rs.getArray("labels"));
        String comment = rs.getString("comment");
        EnumIdentifier enumDef = new EnumIdentifier(cat, schema, name);
        enumDef.setComment(comment);
        enumDef.addEnumValues(labels);
        result.add(enumDef);
      }
      con.releaseSavepoint(sp);
    }
    catch (Exception e)
    {
      con.rollback(sp);
      LogMgr.logMetadataError(new CallerInfo(){}, e, "enum values", sql);
    }
    finally
    {
      JdbcUtils.closeAll(rs, stmt);
    }
    return result;
  }

  private List<String> parseLabels(Array input)
  {
    List<String> result = new ArrayList<>();
    if (input == null) return result;
    try
    {
      Object[] elements = (Object[])input.getArray();

      for (Object element : elements)
      {
        if (element != null)
        {
          result.add(element.toString());
        }
      }
    }
    catch (SQLException ex)
    {
      LogMgr.logError(new CallerInfo(){}, "Could not parse enum labels", ex);
    }
    return result;
  }
}
