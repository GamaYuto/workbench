/*
 * This file is part of SQL Workbench/J, http://www.sql-workbench.net
 *
 * Copyright 2002-2026 Thomas Kellerer
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at.
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * To contact the author please send an email to: support@sql-workbench.net
 *
 */
package workbench.dbms.sqlanywhere;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.db.DropType;
import workbench.db.GenerationOptions;
import workbench.db.JdbcUtils;
import workbench.db.SequenceDefinition;
import workbench.db.SequenceReader;
import workbench.db.WbConnection;

import workbench.storage.DataStore;

import workbench.util.StringUtil;

import static workbench.db.SequenceReader.*;

/**
 * A SequenceReader for SAP SQL Anywhere.
 */
public class SqlAnywhereSequenceReader
  implements SequenceReader
{
  private final WbConnection dbConnection;

  public SqlAnywhereSequenceReader(WbConnection dbConnection)
  {
    this.dbConnection = dbConnection;
  }

  @Override
  public CharSequence getSequenceSource(String catalog, String schema, String sequence, GenerationOptions options)
  {
    SequenceDefinition def = getSequenceDefinition(catalog, schema, sequence);
    if (def == null) return null;

    String source;
    if (options.getDropType() != DropType.none)
    {
      source =
        "DROP SEQUENCE " + def.getObjectNameForDrop(dbConnection) + ";\n\n" +
        "CREATE SEQUENCE " + def.getObjectExpression(dbConnection);
    }
    else
    {
      source = "CREATE OR REPLACE " + def.getObjectExpression(dbConnection);
    }
    Long max = (Long) def.getSequenceProperty(PROP_MAX_VALUE);
    Long min = (Long) def.getSequenceProperty(PROP_MIN_VALUE);
    Long inc = (Long) def.getSequenceProperty(PROP_INCREMENT);
    Long cache = (Long) def.getSequenceProperty(PROP_CACHE_SIZE);
    Long start = (Long) def.getSequenceProperty(PROP_START_VALUE);
    String cycle = (String) def.getSequenceProperty(PROP_CYCLE);

    source += "\n    START WITH " + start;
    source += "\n    INCREMENT BY " + inc;
    source += "\n    MINVALUE " + min;
    long maxMarker = 9223372036854775807L;
    if (max != maxMarker)
    {
      source += "\n    MAXVALUE " + max;
    }
    source += "\n    CACHE " + cache;
    source += "\n    " + cycle;
    source += ";\n";
    return source;
  }

  @Override
  public List<SequenceDefinition> getSequences(String catalogPattern, String schemaPattern, String namePattern)
    throws SQLException
  {
    DataStore ds = getRawSequenceDefinition(catalogPattern, schemaPattern, namePattern);
    List<SequenceDefinition> result = new ArrayList<>(ds.getRowCount());
    for (int row=0; row < ds.getRowCount(); row ++)
    {
      result.add(ds.getUserObject(row, SequenceDefinition.class));
    }
    return result;
  }

  @Override
  public SequenceDefinition getSequenceDefinition(String catalog, String schema, String sequence)
  {
    try
    {
      List<SequenceDefinition> sequences = getSequences(catalog, schema, sequence);
      if (sequences.size() > 0)
      {
        return sequences.get(0);
      }
    }
    catch (SQLException ex)
    {
      LogMgr.logError(new CallerInfo(){}, "Could not retrieve sequence definition", ex);
    }
    return null;
  }

  @Override
  public DataStore getRawSequenceDefinition(String catalog, String schema, String sequence)
  {
    String sql =
      """
      SELECT u.user_name as sequence_schema,
             s.sequence_name,
             s.min_value,
             s.max_value,
             s.start_with,
             s.increment_by,
             case when cycle = 1 then 'CYCLE' else 'NO CYCLE' end as cycle,
             s.cache,
             db_name() as sequence_catalog
      FROM SYS.SYSSEQUENCE s
        join SYS.SYSUSER u on u.user_id = s.owner """;

    int schemaIndex = -1;
    int nameIndex = -1;
    if (StringUtil.isNotBlank(schema))
    {
      sql += "\nWHERE u.user_name LIKE ? ";
      schemaIndex = 1;
    }
    if (StringUtil.isNotEmpty(sequence))
    {
      sql += schemaIndex == 1 ? "\n  AND " : "\n  WHERE ";
      sql += "s.sequence_name LIKE ? ";
      nameIndex = schemaIndex == 1 ? 2 : 1;
    }
    sql += "\nORDER BY u.user_name, s.sequence_name";

    LogMgr.logMetadataSql(new CallerInfo(){}, "sequence definition", sql, schema, sequence);

    PreparedStatement pstmt = null;
    ResultSet rs = null;
    DataStore result = null;
    try
    {
      pstmt = dbConnection.getSqlConnection().prepareStatement(sql);
      if (schemaIndex > 0)
      {
        pstmt.setString(schemaIndex, schema);
      }
      if (nameIndex > 0)
      {
        pstmt.setString(nameIndex, sequence);
      }
      rs = pstmt.executeQuery();
      result = new DataStore(rs, this.dbConnection, true);
      for (int row = 0; row < result.getRowCount(); row++)
      {
        SequenceDefinition seq = createDefinition(result, row);
        result.getRow(row).setUserObject(seq);
      }
    }
    catch (Exception e)
    {
      LogMgr.logMetadataError(new CallerInfo(){}, e, "sequence definition", schema, sequence);
    }
    finally
    {
      JdbcUtils.closeAll(rs, pstmt);
    }

    return result;
  }

  @Override
  public String getSequenceTypeName()
  {
    return SequenceReader.DEFAULT_TYPE_NAME;
  }

  private SequenceDefinition createDefinition(DataStore ds, int row)
  {
    String name = ds.getValueAsString(row, "sequence_name");
    String schema = ds.getValueAsString(row, "sequence_schema");
    String catalog = ds.getValueAsString(row, "sequence_catalog");

    SequenceDefinition def = new SequenceDefinition(catalog, schema, name);
    def.setSequenceProperty(PROP_INCREMENT, ds.getValue(row, "increment_by"));
    def.setSequenceProperty(PROP_MAX_VALUE, ds.getValue(row, "max_value"));
    def.setSequenceProperty(PROP_MIN_VALUE, ds.getValue(row, "min_value"));
    def.setSequenceProperty(PROP_START_VALUE, ds.getValue(row, "start_with"));
    def.setSequenceProperty(PROP_CACHE_SIZE, ds.getValue(row, "cache"));
    def.setSequenceProperty(PROP_CYCLE, ds.getValue(row, "cycle"));
    return def;
  }

}
