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
package workbench.dbms.postgres;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Savepoint;
import java.sql.Statement;
import java.util.List;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.db.IndexDefinition;
import workbench.db.JdbcUtils;
import workbench.db.TableConstraint;
import workbench.db.TableIdentifier;
import workbench.db.UniqueConstraintReader;
import workbench.db.WbConnection;

import workbench.util.CollectionUtil;

public class PostgresUniqueConstraintReader
  implements UniqueConstraintReader
{

  @Override
  public void readUniqueConstraints(TableIdentifier table, List<IndexDefinition> indexList, WbConnection con)
  {
    if (CollectionUtil.isEmpty(indexList))  return;
    if (con == null) return;

    StringBuilder sql = new StringBuilder(500);
    String baseSql = null;

    if (JdbcUtils.hasMinimumServerVersion(con, "9.0"))
    {
      baseSql =
        """
        -- SQL Workbench/J
          select ind.relname as index_name,
                 indschem.nspname as index_schema,
                 cons.conname as constraint_name,
                 cons.condeferrable as deferrable,
                 cons.condeferred as deferred,
                 pg_catalog.obj_description(cons.oid, 'pg_constraint') as remarks,
                 pg_catalog.pg_get_constraintdef(cons.oid) as expression
          from pg_catalog.pg_constraint cons
            join pg_catalog.pg_class tbl ON tbl.oid = cons.conrelid
            join pg_catalog.pg_namespace ns ON ns.oid = tbl.relnamespace
            join pg_catalog.pg_class ind ON ind.oid = cons.conindid
            join pg_catalog.pg_namespace indschem ON indschem.oid = ind.relnamespace
          where cons.contype = 'u'
        """;
    }
    else
    {
      // Prior to 9.0 the unique index supporting the constraint could not be named differently
      // than the constraint itself (and pg_constraint.conindid does not exist there)
      baseSql =
        """
        -- SQL Workbench/J
          select cons.conname as index_name,
                 cns.nspname as index_schema,
                 cons.conname as constraint_name,
                 false as deferrable,
                 false as deferred,
                 null::text as remarks
                 null::text as expression
          from pg_catalog.pg_constraint cons
            join pg_catalog.pg_class tbl ON tbl.oid = cons.conrelid
            join pg_catalog.pg_namespace cns on cns.oid = cons.connamespace
          where cons.contype = 'u'
        """;
    }
    sql.append(
      "select *  \n" +
      "from ( \n");
    sql.append(baseSql);
    sql.append(
      ") t \n" +
      "where (index_name, index_schema) in (");

    boolean first = true;
    int idxCount = 0;

    for (IndexDefinition idx : indexList)
    {
      if (!idx.isUnique() || idx.isPrimaryKeyIndex())
      {
        continue;
      }
      if (first)
      {
        first = false;
      }
      else
      {
        sql.append(", ");
      }
      idxCount ++;
      String schema = con.getMetadata().removeQuotes(idx.getSchema());
      String idxName = con.getMetadata().removeQuotes(idx.getObjectName());
      sql.append(" ('");
      sql.append(idxName);
      sql.append("', '");
      sql.append(schema);
      sql.append("') ");
    }
    sql.append(')');

    if (idxCount == 0)
    {
      return;
    }

    LogMgr.logMetadataSql(new CallerInfo(){}, "unique constraints", sql);

    Statement stmt = null;
    ResultSet rs = null;
    Savepoint sp = null;
    try
    {
      sp = con.setSavepoint();
      stmt = con.createStatement();
      rs = stmt.executeQuery(sql.toString());
      while (rs.next())
      {
        String idxName = rs.getString(1);
        String idxSchema = rs.getString(2);
        String consName = rs.getString(3);
        boolean deferrable = rs.getBoolean("deferrable");
        boolean deferred = rs.getBoolean("deferred");
        String remarks = rs.getString("remarks");
        String expr = rs.getString("expression");
        IndexDefinition def = IndexDefinition.findIndex(indexList, idxName, idxSchema);
        if (def != null)
        {
          TableConstraint cons = TableConstraint.createUniqueConstraint(table, consName, expr);
          cons.setDeferrable(deferrable);
          cons.setInitiallyDeferred(deferred);
          cons.setComment(remarks);
          cons.setConstraintIndex(def);
          def.setUniqueConstraint(cons);
          def.setIncludeIndexForUniqueConstraint(false);
        }
      }
      con.releaseSavepoint(sp);
    }
    catch (SQLException se)
    {
      con.rollback(sp);
      LogMgr.logMetadataError(new CallerInfo(){}, se, "unique constraints", sql);
    }
    finally
    {
      JdbcUtils.closeAll(rs, stmt);
    }
  }

}
