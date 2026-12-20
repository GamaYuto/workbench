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
import workbench.db.DomainIdentifier;
import workbench.db.JdbcUtils;
import workbench.db.ObjectListDataStore;
import workbench.db.ObjectListExtender;
import workbench.db.WbConnection;

import workbench.storage.DataStore;

import workbench.util.SqlUtil;
import workbench.util.StringUtil;

/**
 * An object list extender to read domain definitions from SAP SQL Anywhere.
 */
public class SqlAnywhereDomainReader
  implements ObjectListExtender
{
  @Override
  public List<String> supportedTypes()
  {
    return List.of(DomainIdentifier.DEFAULT_TYPE_NAME);
  }

  @Override
  public boolean isDerivedType()
  {
    return false;
  }

  @Override
  public boolean handlesType(String type)
  {
    return DomainIdentifier.DEFAULT_TYPE_NAME.equalsIgnoreCase(type);
  }

  @Override
  public DataStore getObjectDetails(WbConnection con, DbObject object)
  {
    return null;
  }

  @Override
  public DomainIdentifier getObjectDefinition(WbConnection con, DbObject dbo)
  {
    if (con == null || dbo == null) return null;

    List<DomainIdentifier> domains = readDomains(con, dbo.getSchema(), dbo.getObjectName());
    if (domains.isEmpty())return null;
    return domains.get(0);
  }

  @Override
  public String getObjectSource(WbConnection con, DbObject object)
  {
    if (object instanceof DomainIdentifier domain)
    {
      return buildSource(con, domain);
    }
    DomainIdentifier domain = getObjectDefinition(con, object);
    if (domain != null)
    {
      return buildSource(con, domain);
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
    if (!DbMetadata.typeIncluded(DomainIdentifier.DEFAULT_TYPE_NAME, requestedTypes)) return false;
    List<DomainIdentifier> domains = readDomains(con, aSchema, objects);
    result.addObjects(domains);
    return domains.size() > 0;
  }

  private String buildSource(WbConnection con, DomainIdentifier domain)
  {
    if (domain == null) return null;
    String ddl = "CREATE DOMAIN " + SqlUtil.buildExpression(con, domain);
    ddl += " AS " + domain.getDataType();
    if (!domain.isNullable())
    {
      ddl += " NOT NULL";
    }
    if (StringUtil.isNotEmpty(domain.getDefaultValue()))
    {
      ddl += "\n  DEFAULT " + domain.getDefaultValue();
    }
    if (StringUtil.isNotEmpty(domain.getCheckConstraint()))
    {
      ddl += "\n  " + domain.getCheckConstraint();
    }
    ddl += ";";
    return ddl;
  }

  private List<DomainIdentifier> readDomains(WbConnection dbConnection, String schema, String name)
  {
    String query =
      """
      select db_name() as domain_catalog,
             usr.user_name as domain_schema,
             typ.type_name as domain_name,
             typ."default" as default_value,
             typ."check" as check_condition,
             typ.extended_base_type_str as data_type,
             typ.nulls as nullable
      from sys.sysusertype typ
        join sys.sysuser usr on usr.user_id = typ.creator
      where typ.creator <> 0
      """;

    long start = System.currentTimeMillis();
    if (StringUtil.isNotBlank(schema))
    {
      query += "  \nAND usr.user_name like " + SqlUtil.quoteLiteral(schema);
    }

    if (StringUtil.isNotBlank(name))
    {
      query += "\n  AND typ.type_name like " + SqlUtil.quoteLiteral(name);
    }

    query += "\norder by usr.user_name, typ.type_name";
    final CallerInfo ci = new CallerInfo(){};

    List<DomainIdentifier> domains = new ArrayList<>();

    LogMgr.logMetadataSql(ci, "domains", query);
    Statement stmt = null;
    ResultSet rs = null;
    try
    {
      stmt = dbConnection.createStatementForQuery();
      rs = stmt.executeQuery(query);
      while (rs.next())
      {
        String catalog = rs.getString("domain_catalog");
        String domainSchema = rs.getString("domain_schema");
        String domainName = rs.getString("domain_name");
        DomainIdentifier domain = new DomainIdentifier(catalog, domainSchema, domainName);
        domain.setCheckConstraint(rs.getString("check_condition"));
        domain.setNullable(!"N".equalsIgnoreCase(rs.getString("nullable")));
        domain.setDataType(rs.getString("data_type"));
        domain.setDefaultValue(rs.getString("default_value"));
        domains.add(domain);
      }
      long duration = System.currentTimeMillis() - start;
      LogMgr.logInfo(ci, "Retrieving " + domains.size() + " domains took " + duration + "ms");
    }
    catch (SQLException e)
    {
      LogMgr.logMetadataError(ci, e, "domains", query);
    }
    finally
    {
      JdbcUtils.closeAll(rs, stmt);
    }
    return domains;
  }

}
