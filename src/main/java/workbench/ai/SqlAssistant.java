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
import java.util.List;
import java.util.Map;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.db.DbMetadata;
import workbench.db.DbSettings;
import workbench.db.WbConnection;

/**
 * Does the work of the SQL assistant for one connection, without any window:
 * read the schema, describe the engine, ask the AI and clean up the answer.
 * <br/>
 * The structure of a schema is read only once and then kept, so that the next request is fast.
 * Nothing is ever executed on the database, only the structure (names, columns, keys) is read.
 *
 * @see SchemaContext
 * @see PromptBuilder
 */
public class SqlAssistant
{
  private final WbConnection connection;
  private final Map<SchemaTarget, SchemaContext> contexts = new HashMap<>();
  private volatile SchemaContext running;

  public SqlAssistant(WbConnection connection)
  {
    this.connection = connection;
  }

  public WbConnection getConnection()
  {
    return connection;
  }

  /**
   * The schema (or catalog) the connection currently uses.
   */
  public SchemaTarget getCurrentTarget()
  {
    DbSettings settings = connection.getDbSettings();
    String catalog = connection.getCurrentCatalog();
    if (settings != null && !settings.supportsSchemas())
    {
      return new SchemaTarget(catalog, null);
    }
    return new SchemaTarget(catalog, connection.getCurrentSchema());
  }

  /**
   * Lists the schemas the user can choose from (or the catalogs for a DBMS without schemas).
   * The current schema is always the first entry.
   * <br/>
   * This talks to the database, it must not be called in the event dispatching thread.
   */
  public List<SchemaTarget> listTargets()
  {
    SchemaTarget current = getCurrentTarget();
    List<SchemaTarget> result = new ArrayList<>();
    result.add(current);
    try
    {
      DbMetadata meta = connection.getMetadata();
      DbSettings settings = connection.getDbSettings();
      if (settings == null || settings.supportsSchemas())
      {
        for (String name : meta.getSchemas())
        {
          SchemaTarget target = new SchemaTarget(current.getCatalog(), name);
          if (!result.contains(target)) result.add(target);
        }
      }
      else if (settings.supportsCatalogs())
      {
        for (String name : meta.getCatalogs())
        {
          SchemaTarget target = new SchemaTarget(name, null);
          if (!result.contains(target)) result.add(target);
        }
      }
    }
    catch (Exception ex)
    {
      LogMgr.logWarning(new CallerInfo(){}, "Could not retrieve the list of schemas", ex);
    }
    finally
    {
      endTransaction();
    }
    return result;
  }

  /**
   * Returns the names of all tables and views of the schema.
   * <br/>
   * This talks to the database, it must not be called in the event dispatching thread.
   */
  public List<String> listTableNames(SchemaTarget target)
    throws SQLException
  {
    SchemaContext context = contextFor(target);
    running = context;
    try
    {
      return context.listNames();
    }
    finally
    {
      running = null;
      endTransaction();
    }
  }

  /**
   * Reads the structure of the schema in advance, so that the first request does not have to wait for it.
   * <br/>
   * In a small schema everything is read. In a large schema the names of the tables and the names of their
   * columns are read, because only these are needed for the first step (see {@link TablePicker}).
   * <br/>
   * This talks to the database, it must not be called in the event dispatching thread.
   */
  public void warmUp(SchemaTarget target)
    throws SQLException
  {
    List<String> names = listTableNames(target);
    SchemaContext context = contextFor(target);
    running = context;
    try
    {
      if (needsTablePicking(names))
      {
        context.loadColumnNames();
      }
      else
      {
        context.load("", null);
      }
    }
    finally
    {
      running = null;
      endTransaction();
    }
  }

  /**
   * Checks if the schema is so large that the AI should first choose the tables that are needed
   * (see {@link TablePicker}). In a small schema all tables are described anyway.
   *
   * @param names  the names of all tables and views
   */
  public boolean needsTablePicking(List<String> names)
  {
    return names.size() > SchemaContext.FULL_DETAIL_LIMIT;
  }

  /**
   * Asks the AI which of the tables are needed for the request. Only the names of the tables and of their first
   * columns are sent.
   * <br/>
   * This waits for the answer, it must not be called in the event dispatching thread.
   *
   * @param names  the names of all tables and views
   * @return the names of the tables that are needed, empty if the AI found no table that fits
   */
  public List<String> pickTables(AiProvider provider, SchemaTarget target, List<String> names, String request, String currentSql)
    throws AiException
  {
    AiPrompt prompt = buildPickPrompt(target, names, request, currentSql);
    return TablePicker.parse(provider.complete(prompt), names);
  }

  /**
   * Creates the text for the first step of a large schema: the names of all tables, each with its first columns.
   * <br/>
   * This talks to the database (it reads the column names of the schema once), it must not be called in
   * the event dispatching thread.
   */
  public AiPrompt buildPickPrompt(SchemaTarget target, List<String> names, String request, String currentSql)
  {
    SchemaContext context = contextFor(target);
    running = context;
    try
    {
      return TablePicker.buildPrompt(names, context.loadColumnNames(), request, currentSql);
    }
    finally
    {
      running = null;
      endTransaction();
    }
  }

  /**
   * Reads the structure and creates the text that is sent to the AI.
   * <br/>
   * This talks to the database, it must not be called in the event dispatching thread.
   *
   * @param target         the schema that is described
   * @param request        what the user asked for
   * @param currentSql     the SQL that is already in the editor, may be null
   * @param chosenTables   tables the user chose explicitly, may be null
   *
   * @return the text for the AI, or null if the retrieval was cancelled
   */
  public AiPrompt buildPrompt(SchemaTarget target, String request, String currentSql, Collection<String> chosenTables)
    throws SQLException
  {
    SchemaContext context = contextFor(target);
    running = context;
    try
    {
      AiSchema schema = context.load(request, chosenTables);
      if (schema == null) return null;
      EngineProfile engine = EngineProfile.forConnection(connection);
      return PromptBuilder.build(engine, schema, request, currentSql);
    }
    finally
    {
      running = null;
      endTransaction();
    }
  }

  /**
   * Sends the text to the AI and cleans up the answer.
   * <br/>
   * This waits for the answer, it must not be called in the event dispatching thread.
   */
  public GeneratedSql generate(AiProvider provider, AiPrompt prompt)
    throws AiException
  {
    String answer = provider.complete(prompt);
    String sql = SqlExtractor.extract(answer);
    return new GeneratedSql(sql, answer, provider.getService().getDisplayName(), provider.getModel());
  }

  /**
   * Stops reading the structure (the request to the AI is stopped by interrupting the thread that waits for it).
   */
  public void cancel()
  {
    SchemaContext context = running;
    if (context != null) context.cancel();
  }

  /**
   * Forgets the structure that was read, e.g. because tables were created or changed.
   */
  public synchronized void refresh()
  {
    for (SchemaContext context : contexts.values())
    {
      context.refresh();
    }
  }

  private synchronized SchemaContext contextFor(SchemaTarget target)
  {
    return contexts.computeIfAbsent(target, t -> new SchemaContext(connection, t.getCatalog(), t.getSchema()));
  }

  private void endTransaction()
  {
    try
    {
      connection.endReadOnlyTransaction(new CallerInfo(){});
    }
    catch (Exception ex)
    {
      LogMgr.logDebug(new CallerInfo(){}, "Could not end the read-only transaction", ex);
    }
  }
}
