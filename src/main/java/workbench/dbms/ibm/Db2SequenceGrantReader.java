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
package workbench.dbms.ibm;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.db.DBID;
import workbench.db.JdbcUtils;
import workbench.db.SequenceDefinition;
import workbench.db.SequenceGrantReader;
import workbench.db.WbConnection;

import workbench.util.SqlUtil;
import workbench.util.StringUtil;

public class Db2SequenceGrantReader
  implements SequenceGrantReader
{

  private static final String LUW_QUERY =
    """
    -- SQL Workbench/J
    select p.authid as grantee,
           p.privilege,
           p.grantable
    from sysibmadm.privileges p
    where objecttype = 'SEQUENCE'
      and not exists (select *
                      from syscat.sequences s
                       where s.owner = p.authid
                         and s.seqschema = p.objectschema
                         and s.seqname = p.objectname)
      and p.objectschema = ?
      and p.objectname = ?
    """;

  private static final String ISERIES_QUERY =
    """
    -- SQL Workbench/J
    select a.grantee,
           a.privilege_type as privilege,
           a.is_grantable as grantable
    from qsys2.syssequenceauth a
    where not exists (select *
                      from qsys2.syssequences s
                      where s.sequence_definer = a.grantee
                        and s.sequence_schema = s.sequence_schema
                        and s.sequence_name = s.sequence_name)
     and a.sequence_schema = ?
     and a.sequence_name = ?
    """;

  @Override
  public String getSequenceGrants(WbConnection conn, SequenceDefinition sequence)
  {
    String query = getQuery(conn);
    if (query == null) return null;

    StringBuilder result = new StringBuilder(100);
    ResultSet rs = null;
    String name = sequence.getObjectExpression(conn);

    LogMgr.logMetadataSql(new CallerInfo(){},  "sequence grant", query, sequence.getSchema(), sequence.getSequenceName());

    try (PreparedStatement pstmt = conn.getSqlConnection().prepareStatement(query);)
    {
      pstmt.setString(1, SqlUtil.removeObjectQuotes(sequence.getSchema()));
      pstmt.setString(2, SqlUtil.removeObjectQuotes(sequence.getSequenceName()));

      rs = pstmt.executeQuery();
      while (rs.next())
      {
        String grantee = StringUtil.trim(rs.getString("grantee"));
        String priv = StringUtil.trim(rs.getString("privilege"));
        String grantable = StringUtil.trim(rs.getString("grantable"));
        String sql = "GRANT " + priv + " ON " + name + " TO " + grantee;
        if ("YES".equalsIgnoreCase(grantable))
        {
          sql += " WITH GRANT OPTION";
        }
        sql += ";";
        if (result.length() > 0)
        {
          result.append('\n');
        }
        result.append(sql);
      }
    }
    catch (SQLException ex)
    {
      LogMgr.logMetadataError(new CallerInfo(){}, ex, "sequence grant", query,
        sequence.getSchema(), sequence.getSequenceName());
    }
    finally
    {
      JdbcUtils.close(rs);
    }
    return result.toString();
  }

  public boolean isDB2VersionSupported(WbConnection conn)
  {
    DBID dbid = DBID.fromConnection(conn);
    return dbid == DBID.DB2_LUW || dbid == DBID.DB2_ISERIES;
  }

  private String getQuery(WbConnection conn)
  {
    DBID dbid = DBID.fromConnection(conn);
    if (dbid == DBID.DB2_LUW)
    {
      return LUW_QUERY;
    }
    if (dbid == DBID.DB2_ISERIES)
    {
      char separator = SqlUtil.getCatalogSeparator(conn);
      if (separator == '.') return ISERIES_QUERY;
      return ISERIES_QUERY.replace("from qsys2.", "from qsys2" + separator);
    }
    return null;
  }
}
