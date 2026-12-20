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

import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.stream.Collectors;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;
import workbench.resource.Settings;

import workbench.util.StringUtil;

public class TableGrantReader
{

  /**
   * Return the GRANTs for the given table.
   * <p>
   * Some JDBC drivers return all GRANT privileges separately even if the original
   * GRANT was a GRANT ALL ON object TO user.
   *
   * @see DatabaseMetaData#getTablePrivileges(String, String, String)
   * @return a List with GrantItem objects as returned from the JDBC driver.
   */
  public Collection<GrantItem> getTableGrants(WbConnection dbConnection, TableIdentifier table)
  {
    Collection<GrantItem> result = new HashSet<>();
    ResultSet rs = null;
    Set<String> ignoreGrantors = dbConnection.getDbSettings().getGrantorsToIgnore();
    Set<String> ignoreGrantees = dbConnection.getDbSettings().getGranteesToIgnore();
    boolean ignoreGrantToSelf = dbConnection.getDbSettings().getIgnoreGrantsToSelf();

    long start = System.currentTimeMillis();
    try
    {
      TableIdentifier tbl = table.createCopy();
      tbl.adjustCase(dbConnection);
      if (Settings.getInstance().getDebugMetadataSql())
      {
        LogMgr.logInfo(new CallerInfo(){}, "Calling DatabaseMetaData.getTablePrivileges() using: " + tbl.getRawCatalog() + ", " + tbl.getRawSchema() + ", " + tbl.getRawTableName());
      }
      rs = dbConnection.getSqlConnection().getMetaData().getTablePrivileges(tbl.getRawCatalog(), tbl.getRawSchema(), tbl.getRawTableName());
      boolean useColumnNames = dbConnection.getDbSettings().useColumnNameForMetadata();
      while (rs.next())
      {
        String from = useColumnNames ? rs.getString("GRANTOR") : rs.getString(4);
        if (ignoreGrantors.contains(from)) continue;

        String to = useColumnNames ? rs.getString("GRANTEE") : rs.getString(5);
        if (ignoreGrantees.contains(to)) continue;

        if (ignoreGrantToSelf && StringUtil.equalString(from, to)) continue;

        String what = useColumnNames ? rs.getString("PRIVILEGE") : rs.getString(6);
        boolean grantable = StringUtil.stringToBool(useColumnNames ? rs.getString("IS_GRANTABLE") : rs.getString(7));
        GrantItem grant = new GrantItem(to, what, grantable);
        result.add(grant);
      }
    }
    catch (Exception e)
    {
      LogMgr.logError(new CallerInfo(){}, "Error when retrieving table privileges for "+ table,e);
    }
    finally
    {
      JdbcUtils.close(rs);
    }
    long duration = System.currentTimeMillis() - start;
    LogMgr.logInfo(new CallerInfo(){}, "Calling DatabaseMetaData.getTablePrivileges() for " + table.getTableExpression() + " took: " + duration + "ms");
    return result;
  }

  /**
   * Returns a list of GrantItems for column level grants on the given table.
   *
   * This is automatically called by {@link #getTableGrants()}.
   *
   * @param dbConnection
   * @param table
   */
  protected List<GrantItem> getColumnGrants(WbConnection dbConnection, TableIdentifier table)
  {
    if (!dbConnection.getDbSettings().supportsColumnLevelGrants()) return Collections.emptyList();

    Set<String> ignoreGrantors = dbConnection.getDbSettings().getGrantorsToIgnore();
    Set<String> ignoreGrantees = dbConnection.getDbSettings().getGranteesToIgnore();
    Set<String> privsToIgnore =  dbConnection.getDbSettings().getColumnLevelGrantsToIgnore();
    boolean ignoreGrantToSelf = dbConnection.getDbSettings().getIgnoreGrantsToSelf();

    long start = System.currentTimeMillis();
    ResultResource rr = null;

    List<GrantItem> result = new ArrayList<>();

    try
    {
      TableIdentifier tbl = table.createCopy();
      tbl.adjustCase(dbConnection);
      if (Settings.getInstance().getDebugMetadataSql())
      {
        LogMgr.logInfo(new CallerInfo(){}, "Calling DatabaseMetaData.getColumnPrivileges() using: " + tbl.getRawCatalog() + ", " + tbl.getRawSchema() + ", " + tbl.getRawTableName());
      }
      rr = getColumnPrivileges(dbConnection, tbl.getRawCatalog(), tbl.getRawSchema(), tbl.getRawTableName());
      ResultSet rs = rr.getResultSet();
      boolean useColumnNames = dbConnection.getDbSettings().useColumnNameForMetadata();
      while (rs.next())
      {
        String from = useColumnNames ? rs.getString("GRANTOR") : rs.getString(4);
        if (ignoreGrantors.contains(from)) continue;

        String to = useColumnNames ? rs.getString("GRANTEE") : rs.getString(5);
        if (ignoreGrantees.contains(to)) continue;

        if (ignoreGrantToSelf && StringUtil.equalString(from, to)) continue;

        String what = useColumnNames ? rs.getString("PRIVILEGE") : rs.getString(6);
        if (privsToIgnore.contains(what)) continue;

        String col = useColumnNames ? rs.getString("COLUMN_NAME") : rs.getString(4);
        boolean grantable = StringUtil.stringToBool(useColumnNames ? rs.getString("IS_GRANTABLE") : rs.getString(7));

        GrantItem grant = result.stream().filter(item -> item.isItemFor(what, to)).findFirst().orElse(null);
        if (grant == null)
        {
          grant = new GrantItem(to, what, grantable);
          result.add(grant);
        }
        grant.addColumn(col);
      }
    }
    catch (Exception e)
    {
      LogMgr.logError(new CallerInfo(){}, "Error when retrieving column level privileges for " + table, e);
    }
    finally
    {
      JdbcUtils.closeAll(rr.getResultSet(), rr.getStatement());
    }
    long duration = System.currentTimeMillis() - start;
    LogMgr.logInfo(new CallerInfo(){}, "Calling DatabaseMetaData.getColumnPrivileges() for " + table.getTableExpression() + " took: " + duration + "ms");
    
    result.sort(Comparator.comparing(GrantItem::getGrantee).thenComparing(GrantItem::getPrivilege));
    return result;
  }

  protected ResultResource getColumnPrivileges(WbConnection conn, String catalog, String schema, String tableName)
    throws SQLException
  {
    return new ResultResource(conn.getSqlConnection().getMetaData().getColumnPrivileges(catalog, schema, tableName, null));
  }

  /**
   *  Creates an SQL Statement which can be used to re-create the GRANTs on the
   *  given table.
   *
   *  @return SQL script to GRANT access to the table.
   */
  public StringBuilder getTableGrantSource(WbConnection dbConnection, TableIdentifier table)
  {
    Collection<GrantItem> tableGrants = this.getTableGrants(dbConnection, table);
    List<GrantItem> columnGrants = getColumnGrants(dbConnection, table);

    if (tableGrants.isEmpty() && columnGrants.isEmpty())
    {
      return StringUtil.emptyBuilder();
    }
    StringBuilder result = new StringBuilder();

    // as several grants to several users can be made, we need to collect them per user
    // first, in order to be able to build the complete statements

    // The map's key is the username, and the list contains the privileges granted to that user
    Map<String, List<String>> grants = new HashMap<>();

    for (GrantItem grant : tableGrants)
    {
      String grantee = grant.getGrantee();
      String priv = grant.getPrivilege();
      if (StringUtil.isAnyBlank(grantee, priv)) continue;

      List<String> privs = grants.computeIfAbsent(grantee, g -> new ArrayList<>());
      privs.add(priv.trim());
    }

    String user = dbConnection.getCurrentUser();
    for (Entry<String, List<String>> entry : grants.entrySet())
    {
      String grantee = entry.getKey();
      // Ignore grants to ourself
      if (user != null && user.equalsIgnoreCase(grantee)) continue;

      String privs = entry.getValue().stream().sorted().collect(Collectors.joining(", "));
      result.append("GRANT ");
      result.append(privs);
      result.append(" ON ");
      result.append(table.getTableExpression(dbConnection));
      result.append(" TO ");
      result.append(grantee);
      result.append(";\n");
    }

    for (GrantItem grant : columnGrants)
    {
      String grantee = grant.getGrantee();
      String priv = grant.getPrivilege();
      // Ignore grants to ourself
      if (user != null && user.equalsIgnoreCase(grantee)) continue;

      result.append("GRANT ");
      result.append(priv);
      String cols = grant.getColumns().stream().sorted().collect(Collectors.joining(", "));
      result.append(" (");
      result.append(cols);
      result.append(") ON ");
      result.append(table.getTableExpression(dbConnection));
      result.append(" TO ");
      result.append(grantee);
      result.append(";\n");

    }
    return result;
  }

}
