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
package workbench.ai;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import workbench.db.DBID;

/**
 * Short rules about the SQL dialect of the supported database engines.
 * <br/>
 * The rules are given to the AI so that the generated statement uses the syntax of the
 * engine that the user is connected to (e.g. <tt>FIRST</tt> for Informix and <tt>LIMIT</tt> for PostgreSQL).
 * Only things that are known to work are listed here. For an engine that is not listed
 * the AI is told to use portable SQL.
 *
 * @see EngineProfile
 */
public class DialectNotes
{
  private static final Map<DBID, List<String>> NOTES = new EnumMap<>(DBID.class);

  static
  {
    List<String> postgres = List.of(
      "Unquoted names are folded to lower case. Double-quote names that contain upper case letters, spaces or reserved words, e.g. \"MyTable\".",
      "Strings use single quotes. Concatenate with || or concat().",
      "Case-insensitive search: ILIKE. Type casts: expr::integer or CAST(expr AS integer).",
      "Dates: CURRENT_DATE, now(), date_trunc('month', col), EXTRACT(YEAR FROM col), col + INTERVAL '1 day'.",
      "Aggregates: string_agg(col, ', ' ORDER BY col), count(*) FILTER (WHERE condition).");
    NOTES.put(DBID.Postgres, postgres);
    NOTES.put(DBID.Greenplum, postgres);
    NOTES.put(DBID.Redshift, postgres);
    NOTES.put(DBID.CockroachDB, postgres);
    NOTES.put(DBID.Yugabyte, postgres);
    NOTES.put(DBID.DuckDB, postgres);

    NOTES.put(DBID.Informix, List.of(
      "Limit the number of rows with SELECT FIRST n ... (FIRST goes right after SELECT). Do not use LIMIT or FETCH FIRST.",
      "Do not use double quotes around names or strings: unless DELIMIDENT is set, double quotes are string literals. Use single quotes for strings and leave names unquoted.",
      "Dates: TODAY is the current date, CURRENT is the current datetime. YEAR(d), MONTH(d), DAY(d), WEEKDAY(d) and MDY(month, day, year) work on DATE values.",
      "Adding days to a DATE works directly (date_col + 7). For DATETIME values use INTERVAL (n) DAY TO DAY.",
      "Null handling: NVL(expr, default). There is no ILIKE: use UPPER(col) LIKE UPPER('%text%'). The MATCHES operator uses the wildcards * and ?.",
      "Concatenate with ||. Casts: CAST(expr AS type) or expr::type. BOOLEAN values are 't' and 'f'."));

    NOTES.put(DBID.Oracle, List.of(
      "Limit rows with FETCH FIRST n ROWS ONLY on Oracle 12c or newer. On older versions use WHERE ROWNUM <= n (inside a subquery when the rows must be sorted first).",
      "Unquoted names are stored in upper case. Double-quoted names are case sensitive.",
      "Do not use AS for table aliases (AS is only valid for column aliases). A SELECT without a table needs FROM dual.",
      "Strings use single quotes. Concatenate with ||. Null handling: NVL(expr, default) or COALESCE.",
      "Dates: SYSDATE, TRUNC(date), ADD_MONTHS(date, n), TO_DATE('2024-01-31', 'YYYY-MM-DD'), TO_CHAR(date, 'YYYY-MM').",
      "There is no BOOLEAN column type in SQL, flags are usually NUMBER(1) or CHAR(1)."));

    NOTES.put(DBID.SQL_Server, List.of(
      "Limit rows with SELECT TOP (n) ... or OFFSET n ROWS FETCH NEXT m ROWS ONLY (needs an ORDER BY).",
      "Quote names with [brackets] or double quotes. Strings use single quotes (N'text' for unicode).",
      "Concatenate with + or CONCAT(). Null handling: ISNULL(expr, default) or COALESCE.",
      "Dates: GETDATE(), DATEADD(day, n, d), DATEDIFF(day, a, b), YEAR(d), MONTH(d), CONVERT(varchar, d, 23).",
      "String aggregation: STRING_AGG(col, ', ') on SQL Server 2017 or newer."));

    List<String> mysql = List.of(
      "Limit rows with LIMIT n (and OFFSET m).",
      "Quote names with `backticks`. Strings use single quotes.",
      "Concatenate with CONCAT(a, b). The operator || means OR unless the server runs in ANSI mode.",
      "Dates: NOW(), CURDATE(), DATE_ADD(d, INTERVAL 1 DAY), DATE_FORMAT(d, '%Y-%m'), YEAR(d), MONTH(d).",
      "Null handling: IFNULL(expr, default) or COALESCE. String aggregation: GROUP_CONCAT(col SEPARATOR ', ').");
    NOTES.put(DBID.MySQL, mysql);
    NOTES.put(DBID.MariaDB, mysql);

    NOTES.put(DBID.H2, List.of(
      "Limit rows with LIMIT n (and OFFSET m) at the end of the query.",
      "Unquoted names are stored in upper case. Double-quoted names are case sensitive.",
      "Strings use single quotes. Concatenate with ||.",
      "Dates: CURRENT_DATE, CURRENT_TIMESTAMP, DATEADD('DAY', n, d), DATEDIFF('DAY', a, b), YEAR(d), MONTH(d)."));

    NOTES.put(DBID.HSQLDB, List.of(
      "Limit rows with LIMIT n (and OFFSET m) at the end of the query.",
      "Unquoted names are stored in upper case. Strings use single quotes. Concatenate with ||.",
      "Dates: CURRENT_DATE, CURRENT_TIMESTAMP, YEAR(d), MONTH(d)."));

    NOTES.put(DBID.Derby, List.of(
      "Limit rows with FETCH FIRST n ROWS ONLY at the end of the query. There is no LIMIT.",
      "Unquoted names are stored in upper case. Strings use single quotes. Concatenate with ||.",
      "Dates: CURRENT_DATE, CURRENT_TIMESTAMP."));

    List<String> db2 = List.of(
      "Limit rows with FETCH FIRST n ROWS ONLY at the end of the query.",
      "Unquoted names are stored in upper case. Strings use single quotes. Concatenate with || or CONCAT().",
      "Dates: CURRENT DATE, CURRENT TIMESTAMP, date_col + 1 DAY, YEAR(d), MONTH(d). Null handling: COALESCE(expr, default).");
    NOTES.put(DBID.DB2_LUW, db2);
    NOTES.put(DBID.DB2_ISERIES, db2);
    NOTES.put(DBID.DB2_ZOS, db2);

    NOTES.put(DBID.Firebird, List.of(
      "Limit rows with SELECT FIRST n [SKIP m] ... (right after SELECT) or ROWS n at the end of the query.",
      "Strings use single quotes. Concatenate with ||.",
      "Dates: CURRENT_DATE, CURRENT_TIMESTAMP, DATEADD(DAY, n, d), EXTRACT(YEAR FROM d)."));

    NOTES.put(DBID.SQLite, List.of(
      "Limit rows with LIMIT n (and OFFSET m) at the end of the query.",
      "Strings use single quotes. Concatenate with ||. Null handling: IFNULL(expr, default) or COALESCE.",
      "Dates are stored as text: date('now'), date(col, '+1 day'), strftime('%Y-%m', col)."));

    NOTES.put(DBID.Teradata, List.of(
      "Limit rows with SELECT TOP n ... (right after SELECT).",
      "Strings use single quotes. Concatenate with ||."));
  }

  private DialectNotes()
  {
  }

  /**
   * Returns the dialect rules for the given engine.
   *
   * @return the rules, or an empty list if nothing is known about the engine
   */
  public static List<String> getNotes(DBID id)
  {
    if (id == null) return Collections.emptyList();
    List<String> result = NOTES.get(id);
    return result == null ? Collections.emptyList() : result;
  }
}
