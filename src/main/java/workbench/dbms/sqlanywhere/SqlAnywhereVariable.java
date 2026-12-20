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
package workbench.dbms.sqlanywhere;

import java.sql.SQLException;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.db.DbObject;
import workbench.db.JdbcUtils;
import workbench.db.WbConnection;

import workbench.storage.DataStore;

import workbench.util.SqlUtil;
import workbench.util.StringUtil;

/**
 * A class to represent the information about a single database variable in SQL Anywhere.
 */
public class SqlAnywhereVariable
  implements DbObject
{
  private String variableName;
  private String dataType;
  private String defaultValue;

  public SqlAnywhereVariable(String variable, String dataType)
  {
    this.variableName = variable;
    this.dataType = dataType;
  }

  @Override
  public String getCatalog()
  {
    return null;
  }

  @Override
  public void setCatalog(String catalog)
  {
  }

  @Override
  public void setSchema(String schema)
  {
  }

  @Override
  public String getSchema()
  {
    return null;
  }

  public void setVariableName(String name)
  {
    this.variableName = name;
  }

  public void setDataType(String dataType)
  {
    this.dataType = dataType;
  }

  public String getDataType()
  {
    return dataType;
  }

  public String getDefaultValue()
  {
    return defaultValue;
  }

  public void setDefaultValue(String defaultValue)
  {
    this.defaultValue = defaultValue;
  }

  @Override
  public String getObjectType()
  {
    return SqlAnywhereVariableReader.VARIABLE_TYPE;
  }

  @Override
  public String getObjectName()
  {
    return variableName;
  }

  @Override
  public String getObjectName(WbConnection conn)
  {
    return variableName;
  }

  @Override
  public String getObjectExpression(WbConnection conn)
  {
    return SqlUtil.buildExpression(conn, this);
  }

  @Override
  public String getFullyQualifiedName(WbConnection conn)
  {
    return SqlUtil.fullyQualifiedName(conn, this);
  }

  @Override
  public CharSequence getSource(WbConnection con)
    throws SQLException
  {
    String sql = "CREATE DATABASE VARIABLE " + getObjectExpression(con) + " " + dataType;
    if (StringUtil.isNotBlank(defaultValue))
    {
      sql += " DEFAULT " + defaultValue;
    }
    sql += ";";

    if (con == null) return sql;

    try
    {
      DataStore ds = JdbcUtils.getQueryResult(con, "select " + getFullyQualifiedName(con), false);
      if (ds.getRowCount() > 0)
      {
        Object value = ds.getValue(0, 0);
        if (value != null)
        {
          sql += "\n\n-- current value: " + value;
        }
      }
    }
    catch (Exception ex)
    {
      LogMgr.logError(new CallerInfo(){}, "Could not retrieve variable value", ex);
    }
    return sql;
  }

  @Override
  public String getObjectNameForDrop(WbConnection con)
  {
    return getFullyQualifiedName(con);
  }

  @Override
  public String getComment()
  {
    return null;
  }

  @Override
  public void setComment(String remarks)
  {
  }

  @Override
  public String getDropStatement(WbConnection con, boolean cascade)
  {
    return "DROP DATABASE VARIABLE " + getFullyQualifiedName(con) + ";";
  }

  @Override
  public boolean supportsGetSource()
  {
    return true;
  }

}
