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

import java.util.List;
import java.util.Locale;

import workbench.db.DBID;
import workbench.db.WbConnection;

import workbench.util.StringUtil;

/**
 * Describes the database engine the user is connected to (product, version and SQL dialect).
 * <br/>
 * The description is part of the text that is sent to the AI, so that the generated SQL
 * uses the syntax of this engine.
 *
 * @see DialectNotes
 */
public class EngineProfile
{
  static final String MAX_ROWS_PLACEHOLDER = "%max_rows%";
  private static final int MAX_VERSION_LENGTH = 80;

  private final String dbId;
  private final String productName;
  private final String version;
  private final String limitClause;
  private final List<String> notes;

  /**
   * @param dbId         the id of the DBMS as returned by {@link WbConnection#getDbId()}
   * @param productName  the name of the product as reported by the JDBC driver
   * @param version      the version of the product as reported by the JDBC driver
   * @param limitClause  the template that is used to limit the number of rows (e.g. <tt>LIMIT %max_rows%</tt>), may be null
   */
  public EngineProfile(String dbId, String productName, String version, String limitClause)
  {
    this.dbId = dbId;
    this.productName = StringUtil.isBlank(productName) ? "unknown" : productName.trim();
    this.version = cleanVersion(version);
    this.limitClause = StringUtil.isBlank(limitClause) ? null : limitClause.trim();
    this.notes = DialectNotes.getNotes(DBID.fromID(dbId));
  }

  /**
   * Creates the profile for the engine of the given connection.
   */
  public static EngineProfile forConnection(WbConnection con)
  {
    String limit = null;
    if (con.getDbSettings() != null)
    {
      limit = con.getDbSettings().getLimitClause();
    }
    return new EngineProfile(con.getDbId(), con.getDatabaseProductName(), con.getDatabaseProductVersion(), limit);
  }

  private static String cleanVersion(String version)
  {
    if (StringUtil.isBlank(version)) return "";
    String result = version.trim();
    int eol = result.indexOf('\n');
    if (eol > -1) result = result.substring(0, eol).trim();
    if (result.length() > MAX_VERSION_LENGTH) result = result.substring(0, MAX_VERSION_LENGTH);
    return result;
  }

  public String getDbId()
  {
    return dbId;
  }

  public String getProductName()
  {
    return productName;
  }

  public String getVersion()
  {
    return version;
  }

  /**
   * Returns true if there are specific dialect rules for this engine.
   */
  public boolean isKnownDialect()
  {
    return !notes.isEmpty();
  }

  public List<String> getNotes()
  {
    return notes;
  }

  /**
   * Describes in a sentence how the number of rows is limited for this engine.
   *
   * @return the description, or null if the limit clause for the engine is not known
   */
  public String getLimitDescription()
  {
    if (limitClause == null || !limitClause.contains(MAX_ROWS_PLACEHOLDER)) return null;

    String sample = limitClause.replace(MAX_ROWS_PLACEHOLDER, "10");
    String upper = limitClause.toUpperCase(Locale.ROOT);
    if (upper.startsWith("TOP") || upper.startsWith("FIRST"))
    {
      return "To return only the first rows write: SELECT " + sample + " column_list FROM ... (the clause goes right after SELECT).";
    }
    return "To return only the first rows add this at the end of the query: " + sample;
  }

  /**
   * Returns the text that describes the engine for the AI.
   */
  public String toPromptText()
  {
    StringBuilder result = new StringBuilder(500);
    result.append("Product: ").append(productName);
    if (!version.isEmpty())
    {
      result.append(", version ").append(version);
    }
    result.append('\n');

    if (isKnownDialect())
    {
      result.append("Write SQL in the dialect of ").append(productName).append(". Rules for this engine:\n");
      for (String note : notes)
      {
        result.append("- ").append(note).append('\n');
      }
    }
    else
    {
      result.append("The dialect of this engine is not described here: use portable standard SQL and avoid vendor specific functions.\n");
    }

    String limit = getLimitDescription();
    if (limit != null)
    {
      result.append("- ").append(limit).append('\n');
    }
    return result.toString();
  }

  @Override
  public String toString()
  {
    return productName + (version.isEmpty() ? "" : " " + version) + " (" + dbId + ")";
  }
}
