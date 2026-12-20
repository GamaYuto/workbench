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
package workbench.dbms.oracle;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.db.AbstractConstraintReader;
import workbench.db.ColumnIdentifier;
import workbench.db.JdbcUtils;
import workbench.db.TableConstraint;
import workbench.db.TableDefinition;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import workbench.sql.lexer.SQLLexer;
import workbench.sql.lexer.SQLLexerFactory;
import workbench.sql.lexer.SQLToken;
import workbench.sql.parser.ParserType;

import workbench.util.CollectionUtil;
import workbench.util.SqlUtil;

/**
 * A class to read column and table constraints from Oracle.
 *
 */
public class OracleConstraintReader
  extends AbstractConstraintReader
{
  private final String TABLE_SQL =
    "-- SQL Workbench/J \n" +
    "SELECT " + OracleUtils.getCacheHint() + " constraint_name, search_condition, status, validated \n" +
     "FROM all_constraints cons   \n" +
     "WHERE constraint_type = 'C' \n" +
     " and owner = ? \n" +
     " and table_name = ?  \n";

  public OracleConstraintReader(String dbId)
  {
    super(dbId);
  }

  @Override
  public int getIndexForSchemaParameter()
  {
    return 1;
  }

  @Override
  public int getIndexForCatalogParameter()
  {
    return -1;
  }

  @Override
  public int getIndexForTableNameParameter()
  {
    return 2;
  }

  @Override
  public String getColumnConstraintSql(TableIdentifier tbl)
  {
    return null;
  }

  @Override
  public String getTableConstraintSql(TableIdentifier tbl)
  {
    return TABLE_SQL;
  }

  @Override
  public List<TableConstraint> getTableConstraints(WbConnection dbConnection, TableDefinition def)
  {
    String sql = this.getTableConstraintSql(def.getTable());
    if (sql == null) return null;
    List<TableConstraint> result = CollectionUtil.arrayList();

    TableIdentifier table = def.getTable();

    ResultSet rs = null;
    PreparedStatement stmt = null;

    LogMgr.logMetadataSql(new CallerInfo(){}, "table constraints", sql, table.getRawSchema(), table.getRawTableName());

    try
    {
      long start = System.currentTimeMillis();
      stmt = dbConnection.getSqlConnection().prepareStatement(sql);
      stmt.setString(1, table.getRawSchema());
      stmt.setString(2, table.getRawTableName());

      rs = stmt.executeQuery();
      while (rs.next())
      {
        String name = rs.getString(1);
        String constraint = rs.getString(2);
        String status = rs.getString(3);
        String valid = rs.getString(4);

        if (constraint != null)
        {
          if (hideNNConstraint(name, constraint, def.getColumns())) continue;

          String expression = "(" + constraint + ")";
          if ("DISABLED".equalsIgnoreCase(status))
          {
            expression += " DISABLE";
          }
          if ("NOT VALIDATED".equalsIgnoreCase(valid))
          {
            expression += " NOVALIDATE";
          }
          TableConstraint c = new TableConstraint(table, name, expression);
          c.setIsSystemName(isSystemConstraintName(name));
          result.add(c);
        }
      }
      long duration = System.currentTimeMillis() - start;
      LogMgr.logDebug(new CallerInfo(){}, "Retrieving table constraints for " + table.getFullyQualifiedName(null) + " took " + duration + "ms");
    }
    catch (Exception e)
    {
      LogMgr.logMetadataError(new CallerInfo(){}, e, "table constraints", sql, table.getRawSchema(), table.getRawTableName());
    }
    finally
    {
      JdbcUtils.closeAll(rs, stmt);
    }
    return result;
  }

  /**
   * Checks if the constraint definition is a NOT NULL definition that should be displayed.
   * <p>
   * There are four ways to create a column that is not nullable in Oracle:
   * <p>
   * create table foo (id integer not null);
   * --> the column will be marked as NOT NULL and a check constraints with a system name will be created in all_constraints
   * <p>
   * create table foo (id integer constraint id_not_null not null);
   * --> the column will be marked as NOT NULL and a check constraint with the specified name will created in all_constraints
   * <p>
   * create table foo (id integer check (id is not null));
   * --> the column will be marked as NULLABLE and a check constraint with a system name will be created in all_constraints
   * <p>
   * create table foo (id integer constraint id_not_null check (id is not null));
   * --> the column will be marked as NULLABLE and a check constraint with the specified name will be created in all_constraints
   */
  protected boolean hideNNConstraint(String name, String definition, List<ColumnIdentifier> columns)
  {
    try
    {
      SQLLexer lexer = SQLLexerFactory.createLexer(ParserType.Oracle, definition);
      SQLToken tok = lexer.getNextToken(false, false);
      if (tok == null) return false;

      if (!tok.isIdentifier()) return false;
      String colName = SqlUtil.removeObjectQuotes(tok.getText());

      ColumnIdentifier colId = ColumnIdentifier.findColumnInList(columns, colName);
      if (colId == null) return false;

      // If no further tokens exist, this cannot be a not null constraint
      tok = lexer.getNextToken(false, false);
      if (tok == null) return false;
      if (!"IS NOT NULL".equalsIgnoreCase(tok.getContents())) return false;

      SQLToken tok2 = lexer.getNextToken(false, false);
      if (tok2 != null) return false; // another token means this can't be a simple NOT NULL constraint
      boolean systemConstraint = isSystemConstraintName(name);

      if (colId.isNullable())
      {
        // column is nullable but has a not null constraint
        String check = "CHECK (" + definition + ")";
        if (systemConstraint)
        {
          colId.setConstraint(check);
        }
        else
        {
          colId.setConstraint("CONSTRAINT " + name + " " + check);
        }
      }
      else
      {
        if (!systemConstraint)
        {
          // only show the column constraint if it is a named constraint
          // in that case the column was defined as "col_name type constraint xxxx not null"
          colId.setConstraint("CONSTRAINT " + name + " NOT NULL");
        }
      }
      return true;
    }
    catch (Exception e)
    {
      return false;
    }
  }

}
