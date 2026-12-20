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
package workbench.dbms.mssql;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.db.DbMetadata;
import workbench.db.IndexDefinition;
import workbench.db.JdbcIndexReader;
import workbench.db.JdbcUtils;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import workbench.util.StringUtil;

public class SqlServerIndexReader
  extends JdbcIndexReader
{
  private final boolean checkOptions;
  private final boolean checkFilteredIndex;

  public SqlServerIndexReader(DbMetadata meta)
  {
    super(meta);
    checkOptions = SqlServerUtil.isSqlServer2005(meta.getWbConnection());
    checkFilteredIndex = SqlServerUtil.isSqlServer2008(meta.getWbConnection());
  }

  @Override
  public String getSQLKeywordForType(String type)
  {
    if (type == null) return "";
    if (type.equals("NORMAL")) return "NONCLUSTERED";
    return type;
  }

  @Override
  public void processIndexList(Collection<IndexDefinition> indexList)
  {
    if (!checkFilteredIndex) return;

    int indexCount = 0;
    StringBuilder values = new StringBuilder(indexList.size() * 50);
    for (IndexDefinition index : indexList)
    {
      String idxName = metaData.removeQuotes(index.getName());
      String schema = metaData.removeQuotes(index.getSchema());
      if (indexCount > 0) values.append(',');
      values.append("('");
      values.append(schema);
      values.append("','");
      values.append(idxName);
      values.append("')");
      indexCount++;
    }

    // SQL Server doesn't support a multi-column IN condition (e.g. where (a,b) in ( ('foo', 'bar'), ('bar', 'foo'))
    // so we use a JOIN against a VALUES clause
    String query =
      """
      -- SQL Workbench/J
      select sh.name as schema_name,
             ix.name as index_name,
             ix.filter_definition
      from sys.indexes ix with (nolock)
        join sys.all_objects ao with (nolock) on ao.object_id = ix.object_id
        join sys.schemas sh with (nolock) on sh.schema_id = ao.schema_id
        join (
           values %1s
        ) as names (schema_name, index_name) on names.schema_name = sh.name and names.index_name = ix.name
      """.formatted(values);

    LogMgr.logMetadataSql(new CallerInfo(){}, "index information", query);
    WbConnection con = this.metaData.getWbConnection();

    Statement stmt = null;
    ResultSet rs = null;
    try
    {
      stmt = con.createStatementForQuery();
      rs = stmt.executeQuery(query);
      while (rs.next())
      {
        String schema = rs.getString(1);
        String idxName = rs.getString(2);
        String filter = rs.getString(3);
        IndexDefinition idx = findIndexBySchemaAndName(indexList, schema, idxName);
        if (idx != null)
        {
          idx.setFilterExpression(filter);
        }
      }
    }
    catch (Exception e)
    {
      LogMgr.logMetadataError(new CallerInfo(){}, e, "index information", query);
    }
    finally
    {
      JdbcUtils.closeAll(rs, stmt);
    }
  }

  @Override
  public String getIndexOptions(TableIdentifier table, IndexDefinition index)
  {
    if (!checkOptions) return null;

    PreparedStatement pstmt = null;
    ResultSet rs = null;

    String filterCol = checkFilteredIndex ? "ix.filter_definition" : "null as filter_definition";

    String sql =
      """
      -- SQL Workbench/J
      select ix.ignore_dup_key, ix.is_padded, ic.is_included_column, ix.fill_factor, %1s, col.name as column_name
      from sys.index_columns ic with (nolock)
        join sys.columns col with (nolock) on col.object_id = ic.object_id and col.column_id = ic.column_id
        join sys.indexes ix with (nolock) on ix.index_id = ic.index_id and ix.object_id = col.object_id
        join sys.all_objects ao with (nolock) on ao.object_id = ix.object_id
        join sys.schemas sh with (nolock) on sh.schema_id = ao.schema_id
      where ix.name = ?
        and ao.name = ?
        and sh.name = ?
      order by ic.index_column_id
     """.formatted(filterCol);

    LogMgr.logMetadataSql(new CallerInfo(){}, "index information", sql, index.getName(), table.getRawTableName(), table.getRawSchema());

    List<String> cols = new ArrayList<>();
    boolean ignoreDups = false;
    boolean isPadded = false;
    int fillFactor = -1;
    String filter = null;
    try
    {
      pstmt = this.metaData.getSqlConnection().prepareStatement(sql);
      pstmt.setString(1, index.getName());
      pstmt.setString(2, table.getRawTableName());
      pstmt.setString(3, table.getRawSchema());
      rs = pstmt.executeQuery();
      boolean first = true;
      while (rs.next())
      {
        if (first)
        {
          ignoreDups = rs.getBoolean("ignore_dup_key");
          isPadded = rs.getBoolean("is_padded");
          fillFactor = rs.getInt("fill_factor");
          filter = rs.getString("filter_definition");
          first = false;
        }
        boolean isIncluded = rs.getBoolean("is_included_column");
        if (isIncluded)
        {
          cols.add(rs.getString("column_name"));
        }
      }
    }
    catch (SQLException ex)
    {
      LogMgr.logMetadataError(new CallerInfo(){}, ex, "index information", sql, index.getName(), table.getRawTableName(), table.getRawSchema());
    }
    finally
    {
      JdbcUtils.closeAll(rs, pstmt);
    }

    StringBuilder options = new StringBuilder(cols.size() * 20);
    if (cols.size() > 0)
    {
      options.append("\n   INCLUDE (");
      for (int i=0; i < cols.size(); i++)
      {
        if (i > 0) options.append(", ");
        options.append(cols.get(i));
      }
      options.append(')');
      index.getSourceOptions().addConfigSetting(KEY_INCLUDED_COLS, StringUtil.listToString(cols, ','));
    }

    if (StringUtil.isNotBlank(filter))
    {
      options.append("\n   WHERE ");
      options.append(filter.trim());
      index.setFilterExpression(filter.trim());
    }

    if (isPadded || ignoreDups || fillFactor > 0)
    {
      options.append("\n   WITH (");
      int optCount = 0;
      if (ignoreDups)
      {
        options.append("IGNORE_DUP_KEY = ON");
        optCount ++;
        index.getSourceOptions().addConfigSetting("ignore_dup_key", "true");
      }

      if (fillFactor > 0)
      {
        if (optCount > 0) options.append(", ");
        options.append("FILLFACTOR = ");
        options.append(fillFactor);
        optCount ++;
        index.getSourceOptions().addConfigSetting("fillfactor", Integer.toString(fillFactor));
      }
      if (isPadded)
      {
        if (optCount > 0) options.append(", ");
        options.append("PAD_INDEX = ON");
        index.getSourceOptions().addConfigSetting("pad_index", "true");
        optCount ++;
      }
      options.append(')');
    }
    return options.toString();
  }

  @Override
  public boolean supportsFilterCondition()
  {
    return SqlServerUtil.isSqlServer2008(metaData.getWbConnection());
  }

  @Override
  public boolean supportsIndexList()
  {
    return SqlServerUtil.isSqlServer2005(metaData.getWbConnection());
  }

  @Override
  public List<IndexDefinition> getIndexes(String catalogPattern, String schemaPattern, String tablePattern, String indexNamePattern)
  {
    if (SqlServerUtil.isSqlServer2005(metaData.getWbConnection()))
    {
      return super.getIndexes(catalogPattern, schemaPattern, tablePattern, indexNamePattern);
    }
    return Collections.emptyList();
  }

}
