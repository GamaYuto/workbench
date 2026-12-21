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

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import workbench.gui.dbobjects.erd.ErdModel;
import workbench.gui.dbobjects.erd.ErdTable;

import workbench.util.StringUtil;

/**
 * Reads the structure of one schema and keeps it, so that the next request in the same connection does not have to read it again.
 * <br/>
 * <ul>
 * <li>A normal schema (up to {@link #FULL_DETAIL_LIMIT} tables and views) is read completely: all tables, columns, keys,
 *     foreign keys and views.</li>
 * <li>For a very large schema, reading everything would take too long and the text would be too big for the AI.
 *     Then the columns are only read for the tables that match the request (see {@link TableSelector}), for the tables
 *     the user picked explicitly, and for the tables they reference. All other tables are listed by name.</li>
 * </ul>
 */
public class SchemaContext
{
  public static final int FULL_DETAIL_LIMIT = 120;
  public static final int RELEVANT_LIMIT = 40;
  static final int MAX_WORD_MATCHES_WITH_CHOICE = 15;
  private static final int MAX_LISTED_NAMES = 400;

  private final SchemaReader reader;
  private final String catalog;
  private final String schema;
  private final int fullDetailLimit;
  private final int relevantLimit;

  private List<TableIdentifier> tables;
  private List<TableIdentifier> views;
  private Map<String, List<String>> columnNames;
  private final Map<String, AiSchema> cache = new HashMap<>();

  /**
   * Creates the context for the schema that is currently used by the connection.
   */
  public static SchemaContext forCurrentSchema(WbConnection con)
  {
    return new SchemaContext(con, con.getCurrentCatalog(), con.getCurrentSchema());
  }

  public SchemaContext(WbConnection con, String catalog, String schema)
  {
    this(new SchemaReader(con), catalog, schema, FULL_DETAIL_LIMIT, RELEVANT_LIMIT);
  }

  SchemaContext(SchemaReader reader, String catalog, String schema, int fullDetailLimit, int relevantLimit)
  {
    this.reader = reader;
    this.catalog = catalog;
    this.schema = schema;
    this.fullDetailLimit = fullDetailLimit;
    this.relevantLimit = relevantLimit;
  }

  public String getSchemaName()
  {
    return StringUtil.isBlank(schema) ? catalog : schema;
  }

  public void cancel()
  {
    reader.cancel();
  }

  /**
   * Forgets everything that was read, e.g. because tables were created or changed.
   */
  public synchronized void refresh()
  {
    tables = null;
    views = null;
    columnNames = null;
    cache.clear();
  }

  /**
   * Returns the names of the columns of all tables and views of the schema (read with one call and then kept).
   * If the driver can not deliver them, the result is empty: the assistant then works with the names of the tables only.
   */
  public synchronized Map<String, List<String>> loadColumnNames()
  {
    if (columnNames == null)
    {
      reader.resetCancel();
      try
      {
        columnNames = reader.readColumnNames(catalog, schema);
      }
      catch (Exception ex)
      {
        LogMgr.logWarning(new CallerInfo(){}, "Could not read the column names of the schema", ex);
        columnNames = new HashMap<>();
      }
      if (reader.isCancelled())
      {
        // incomplete, do not keep it
        Map<String, List<String>> partial = columnNames;
        columnNames = null;
        return partial;
      }
    }
    return columnNames;
  }

  /**
   * Returns the names of all tables and views, sorted by name (e.g. to let the user choose tables).
   */
  public synchronized List<String> listNames()
    throws SQLException
  {
    reader.resetCancel();
    readNames();
    List<String> result = new ArrayList<>(tables.size() + views.size());
    for (TableIdentifier id : tables) result.add(id.getRawTableName());
    for (TableIdentifier id : views) result.add(id.getRawTableName());
    result.sort(String.CASE_INSENSITIVE_ORDER);
    return result;
  }

  /**
   * Returns the structure that is needed for the given request.
   *
   * @param request       what the user asked for, used to find the relevant tables in a large schema
   * @param chosenTables  tables the user chose explicitly (may be null)
   * @return the structure, or null if the retrieval was cancelled
   */
  public synchronized AiSchema load(String request, Collection<String> chosenTables)
    throws SQLException
  {
    reader.resetCancel();
    readNames();

    List<TableIdentifier> selectedTables = tables;
    List<TableIdentifier> selectedViews = views;
    if (tables.size() + views.size() > fullDetailLimit)
    {
      Set<String> wanted = new LinkedHashSet<>();
      if (chosenTables != null)
      {
        for (String name : chosenTables) wanted.add(name.toLowerCase(Locale.ROOT));
      }
      List<String> allNames = new ArrayList<>();
      for (TableIdentifier id : tables) allNames.add(id.getRawTableName());
      for (TableIdentifier id : views) allNames.add(id.getRawTableName());
      // if tables were chosen (by the user or by the AI), fewer tables found by comparing words are needed:
      // reading the definition of every table takes time
      int wordMatches = wanted.isEmpty() ? relevantLimit : Math.min(relevantLimit, MAX_WORD_MATCHES_WITH_CHOICE);
      for (String name : TableSelector.select(allNames, request, wordMatches))
      {
        wanted.add(name.toLowerCase(Locale.ROOT));
      }
      selectedTables = filter(tables, wanted);
      selectedViews = filter(views, wanted);
    }

    String key = createKey(selectedTables, selectedViews);
    AiSchema cached = cache.get(key);
    if (cached != null) return cached;

    ErdModel model = reader.readTables(selectedTables);
    if (model == null) return null;
    List<ErdTable> viewDefinitions = reader.readViews(selectedViews);
    if (reader.isCancelled()) return null;

    AiSchema result = createSchema(model, viewDefinitions);
    cache.put(key, result);
    return result;
  }

  private AiSchema createSchema(ErdModel model, List<ErdTable> viewDefinitions)
  {
    // everything that is already described (this includes the tables that were added because they are referenced)
    Set<String> described = new HashSet<>();
    for (ErdTable table : model.getTables()) described.add(table.getName().toLowerCase(Locale.ROOT));
    for (ErdTable view : viewDefinitions) described.add(view.getName().toLowerCase(Locale.ROOT));

    List<String> others = new ArrayList<>();
    int omitted = 0;
    List<TableIdentifier> all = new ArrayList<>(tables);
    all.addAll(views);
    for (TableIdentifier id : all)
    {
      if (described.contains(id.getRawTableName().toLowerCase(Locale.ROOT))) continue;
      if (others.size() < MAX_LISTED_NAMES)
      {
        others.add(id.getRawTableName());
      }
      else
      {
        omitted++;
      }
    }
    return new AiSchema(getSchemaName(), model, viewDefinitions, others, omitted);
  }

  private void readNames()
    throws SQLException
  {
    if (tables == null)
    {
      tables = reader.listTables(catalog, schema);
    }
    if (views == null)
    {
      views = reader.listViews(catalog, schema);
    }
  }

  private static List<TableIdentifier> filter(List<TableIdentifier> source, Set<String> lowerCaseNames)
  {
    List<TableIdentifier> result = new ArrayList<>();
    for (TableIdentifier id : source)
    {
      if (lowerCaseNames.contains(id.getRawTableName().toLowerCase(Locale.ROOT))) result.add(id);
    }
    return result;
  }

  private static String createKey(List<TableIdentifier> tableList, List<TableIdentifier> viewList)
  {
    StringBuilder key = new StringBuilder();
    for (TableIdentifier id : tableList) key.append("t:").append(id.getRawTableName()).append('|');
    for (TableIdentifier id : viewList) key.append("v:").append(id.getRawTableName()).append('|');
    return key.toString();
  }
}
