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
package workbench.db.explain;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Savepoint;
import java.sql.Statement;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.db.DBID;
import workbench.db.JdbcUtils;
import workbench.db.WbConnection;

import workbench.util.CollectionUtil;
import workbench.util.SqlUtil;
import workbench.util.StringUtil;

/**
 * Retrieves the execution plan of a statement from the database server.
 *
 * Supported are PostgreSQL (<tt>EXPLAIN (FORMAT JSON)</tt>) and Informix
 * (<tt>SET EXPLAIN ON AVOID_EXECUTE</tt> and the plan from <tt>sysmaster:syssqexplain</tt>).
 *
 * @see PostgresPlanParser
 * @see InformixPlanParser
 */
public class ExplainRunner
{
  private static final Set<String> EXPLAINABLE_VERBS = CollectionUtil.caseInsensitiveSet(
    "SELECT", "WITH", "VALUES", "TABLE", "INSERT", "UPDATE", "DELETE", "MERGE", "CREATE", "DECLARE", "EXECUTE", "(");

  private static final Set<String> READ_ONLY_VERBS = CollectionUtil.caseInsensitiveSet("SELECT", "WITH", "VALUES", "TABLE", "(");

  // Statements that change data (also inside a CTE) or that create a table (SELECT ... INTO)
  private static final Pattern CHANGES_DATA = Pattern.compile("\\b(insert|update|delete|merge|into)\\b", Pattern.CASE_INSENSITIVE);

  private volatile Statement currentStatement;

  /**
   * Check if the execution plan can be retrieved for the given connection.
   */
  public static boolean isSupported(WbConnection conn)
  {
    return conn != null && (DBID.Postgres.isDB(conn) || DBID.Informix.isDB(conn));
  }

  /**
   * Check if the statement can be executed to show the real times (EXPLAIN ANALYZE).
   *
   * Only PostgreSQL supports this.
   */
  public static boolean supportsAnalyze(WbConnection conn)
  {
    return conn != null && DBID.Postgres.isDB(conn);
  }

  /**
   * Check if the statement can be explained for the given connection.
   *
   * For Informix only statements that read data are accepted: the statement itself is sent to the
   * server (with SET EXPLAIN ON AVOID_EXECUTE) and must never change data.
   */
  public static boolean isExplainable(WbConnection conn, String sql)
  {
    if (conn != null && DBID.Informix.isDB(conn))
    {
      return isSafeToAnalyze(sql);
    }
    return isExplainable(sql);
  }

  /**
   * Returns the statement that retrieves the execution plan.
   *
   * @param sql      the statement to explain
   * @param analyze  if true the statement will be executed and the real times are returned
   */
  public static String buildExplainSql(String sql, boolean analyze)
  {
    String stmt = SqlUtil.trimSemicolon(StringUtil.trimToEmpty(sql)).trim();
    String options = analyze ? "ANALYZE, BUFFERS, FORMAT JSON" : "FORMAT JSON";
    return "EXPLAIN (" + options + ") " + stmt;
  }

  /**
   * Check if the type of statement can be explained at all.
   */
  public static boolean isExplainable(String sql)
  {
    String verb = getVerb(sql);
    return verb.length() > 0 && EXPLAINABLE_VERBS.contains(verb);
  }

  /**
   * Check if EXPLAIN ANALYZE can be used safely for the statement.
   *
   * ANALYZE really executes the statement, so it is only allowed for statements that only read data.
   * The check is conservative: a statement that contains a word that looks like a data change
   * (outside of literals and comments) is not accepted.
   */
  public static boolean isSafeToAnalyze(String sql)
  {
    String verb = getVerb(sql);
    if (!READ_ONLY_VERBS.contains(verb)) return false;
    return !CHANGES_DATA.matcher(removeLiteralsAndComments(sql)).find();
  }

  private static String getVerb(String sql)
  {
    if (StringUtil.isBlank(sql)) return "";
    String verb = SqlUtil.getSqlVerb(sql.trim());
    if (verb == null) return "";
    return verb.toUpperCase(Locale.ROOT);
  }

  /**
   * Replace everything that is not SQL code (string literals, quoted identifiers, comments) with spaces.
   */
  static String removeLiteralsAndComments(String sql)
  {
    if (sql == null) return "";
    int len = sql.length();
    StringBuilder result = new StringBuilder(len);
    int i = 0;
    while (i < len)
    {
      char c = sql.charAt(i);
      if (c == '\'' || c == '"')
      {
        // quotes are escaped by doubling them, which works with this loop as well:
        // the string is "closed" and "opened" again
        int end = sql.indexOf(c, i + 1);
        i = (end < 0) ? len : end + 1;
        result.append(' ');
      }
      else if (c == '-' && i + 1 < len && sql.charAt(i + 1) == '-')
      {
        int end = sql.indexOf('\n', i);
        i = (end < 0) ? len : end;
        result.append(' ');
      }
      else if (c == '/' && i + 1 < len && sql.charAt(i + 1) == '*')
      {
        int end = sql.indexOf("*/", i + 2);
        i = (end < 0) ? len : end + 2;
        result.append(' ');
      }
      else if (c == '$')
      {
        // dollar quoting: $$...$$ or $tag$...$tag$
        int tagEnd = sql.indexOf('$', i + 1);
        String tag = (tagEnd < 0) ? null : sql.substring(i, tagEnd + 1);
        if (tag != null && isDollarTag(tag))
        {
          int end = sql.indexOf(tag, tagEnd + 1);
          i = (end < 0) ? len : end + tag.length();
          result.append(' ');
        }
        else
        {
          result.append(c);
          i++;
        }
      }
      else
      {
        result.append(c);
        i++;
      }
    }
    return result.toString();
  }

  private static boolean isDollarTag(String tag)
  {
    // tag includes both dollar signs
    for (int i = 1; i < tag.length() - 1; i++)
    {
      char c = tag.charAt(i);
      if (!Character.isLetterOrDigit(c) && c != '_') return false;
    }
    return true;
  }

  /**
   * Retrieve the execution plan from the database.
   *
   * This method must not be called on the EDT. In a connection that is not in auto commit mode
   * a savepoint is used so that a failing EXPLAIN does not invalidate the transaction of the user.
   *
   * @param conn     the connection
   * @param sql      the statement to explain
   * @param analyze  if true, the statement is executed (use {@link #isSafeToAnalyze(java.lang.String)} to check this before)
   * @return the plan
   * @throws SQLException if the plan could not be retrieved or if it could not be understood
   */
  public ExplainPlan explain(WbConnection conn, String sql, boolean analyze)
    throws SQLException
  {
    if (!isSupported(conn))
    {
      throw new SQLException("Execution plans are not supported for this DBMS");
    }

    if (DBID.Informix.isDB(conn))
    {
      return explainInformix(conn.getSqlConnection(), sql);
    }

    Connection jdbc = conn.getSqlConnection();
    String explainSql = buildExplainSql(sql, analyze);

    Savepoint savepoint = null;
    String json;
    try
    {
      if (!jdbc.getAutoCommit())
      {
        savepoint = jdbc.setSavepoint();
      }
      json = readPlanText(jdbc, explainSql);
      if (savepoint != null)
      {
        jdbc.releaseSavepoint(savepoint);
      }
    }
    catch (SQLException ex)
    {
      if (savepoint != null)
      {
        try
        {
          jdbc.rollback(savepoint);
        }
        catch (SQLException rollbackError)
        {
          LogMgr.logWarning(new CallerInfo(){}, "Could not rollback to savepoint", rollbackError);
        }
      }
      throw ex;
    }

    try
    {
      return PostgresPlanParser.parse(json);
    }
    catch (IllegalArgumentException iae)
    {
      LogMgr.logError(new CallerInfo(){}, "Could not parse the execution plan: " + json, iae);
      throw new SQLException("Could not understand the execution plan: " + iae.getMessage(), iae);
    }
  }

  /**
   * Run the given statement and return the text of the first column of all rows.
   */
  String readPlanText(Connection jdbc, String explainSql)
    throws SQLException
  {
    Statement stmt = null;
    ResultSet rs = null;
    try
    {
      stmt = jdbc.createStatement();
      currentStatement = stmt;
      LogMgr.logDebug(new CallerInfo(){}, "Retrieving the execution plan using: " + explainSql);
      rs = stmt.executeQuery(explainSql);
      StringBuilder result = new StringBuilder(1000);
      while (rs.next())
      {
        String line = rs.getString(1);
        if (line != null)
        {
          if (result.length() > 0) result.append('\n');
          result.append(line);
        }
      }
      if (result.length() == 0)
      {
        throw new SQLException("The database did not return an execution plan");
      }
      return result.toString();
    }
    finally
    {
      currentStatement = null;
      JdbcUtils.close(rs, stmt);
    }
  }

  /**
   * Retrieve the estimated plan from Informix.
   *
   * <p>With <tt>SET EXPLAIN ON AVOID_EXECUTE</tt> the server only prepares the statement and records
   * the plan, the statement is not executed. The plan is then read from <tt>sysmaster:syssqexplain</tt>
   * for the current session, so no access to the sqexplain.out file on the server is necessary.</p>
   */
  ExplainPlan explainInformix(Connection jdbc, String sql)
    throws SQLException
  {
    String stmtSql = SqlUtil.trimSemicolon(StringUtil.trimToEmpty(sql)).trim();
    if (!isSafeToAnalyze(stmtSql))
    {
      // AVOID_EXECUTE should prevent the execution, but we never risk changing data
      throw new SQLException("Only statements that read data can be explained for Informix");
    }

    Statement stmt = null;
    try
    {
      stmt = jdbc.createStatement();
      currentStatement = stmt;
      stmt.execute("SET EXPLAIN ON AVOID_EXECUTE");
      try
      {
        boolean hasResult = stmt.execute(stmtSql);
        if (hasResult)
        {
          JdbcUtils.closeResult(stmt.getResultSet());
        }
      }
      finally
      {
        stmt.execute("SET EXPLAIN OFF");
      }
    }
    finally
    {
      currentStatement = null;
      JdbcUtils.closeStatement(stmt);
    }

    InformixPlanRow row = readInformixPlan(jdbc, stmtSql);
    if (row == null || StringUtil.isBlank(row.plan))
    {
      throw new SQLException("Informix did not return a plan for this statement in sysmaster:syssqexplain");
    }

    try
    {
      return InformixPlanParser.parse(row.plan, row.cost, row.rows);
    }
    catch (IllegalArgumentException iae)
    {
      LogMgr.logError(new CallerInfo(){}, "Could not parse the Informix execution plan: " + row.plan, iae);
      throw new SQLException("Could not understand the execution plan: " + iae.getMessage(), iae);
    }
  }

  static final String INFORMIX_PLAN_QUERY =
    "SELECT sqx_sdbno, sqx_estcost, sqx_estrows, sqx_sqlstatement, sqx_sqlstatementplan " +
    "FROM sysmaster:syssqexplain " +
    "WHERE sqx_sessionid = DBINFO('sessionid') " +
    "ORDER BY sqx_sdbno";

  static class InformixPlanRow
  {
    final String statement;
    final String plan;
    final Double cost;
    final Double rows;

    InformixPlanRow(String statement, String plan, Double cost, Double rows)
    {
      this.statement = statement;
      this.plan = plan;
      this.cost = cost;
      this.rows = rows;
    }
  }

  private InformixPlanRow readInformixPlan(Connection jdbc, String sql)
    throws SQLException
  {
    Statement stmt = null;
    ResultSet rs = null;
    java.util.List<InformixPlanRow> rows = new java.util.ArrayList<>();
    try
    {
      stmt = jdbc.createStatement();
      currentStatement = stmt;
      LogMgr.logDebug(new CallerInfo(){}, "Retrieving the Informix execution plan using: " + INFORMIX_PLAN_QUERY);
      rs = stmt.executeQuery(INFORMIX_PLAN_QUERY);
      while (rs.next())
      {
        Double cost = getDouble(rs, 2);
        Double estRows = getDouble(rs, 3);
        rows.add(new InformixPlanRow(rs.getString(4), rs.getString(5), cost, estRows));
      }
    }
    finally
    {
      currentStatement = null;
      JdbcUtils.close(rs, stmt);
    }
    return findInformixPlan(rows, sql);
  }

  private static Double getDouble(ResultSet rs, int column)
    throws SQLException
  {
    Object value = rs.getObject(column);
    if (value instanceof Number n) return n.doubleValue();
    return value == null ? null : InformixPlanParser.toNumber(value.toString().trim());
  }

  /**
   * Find the plan of the given statement in the rows of syssqexplain.
   *
   * The statement text is compared ignoring whitespace and case. If no statement matches,
   * the last row that contains a plan and is not one of our own statements is used.
   */
  static InformixPlanRow findInformixPlan(java.util.List<InformixPlanRow> rows, String sql)
  {
    String wanted = normalizeForCompare(sql);
    InformixPlanRow last = null;
    for (InformixPlanRow row : rows)
    {
      if (row == null || StringUtil.isBlank(row.plan)) continue;
      String stmt = normalizeForCompare(row.statement);
      if (stmt.contains("syssqexplain") || stmt.startsWith("setexplain")) continue;
      if (stmt.equals(wanted)) return row;
      last = row;
    }
    return last;
  }

  private static String normalizeForCompare(String sql)
  {
    if (sql == null) return "";
    String clean = SqlUtil.trimSemicolon(sql.trim());
    StringBuilder result = new StringBuilder(clean.length());
    for (int i = 0; i < clean.length(); i++)
    {
      char c = clean.charAt(i);
      if (!Character.isWhitespace(c)) result.append(Character.toLowerCase(c));
    }
    return result.toString();
  }

  /**
   * Cancel the retrieval of the plan, can be called from any thread.
   */
  public void cancel()
  {
    SqlUtil.cancelStatement(new CallerInfo(){}, currentStatement);
  }
}
