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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import workbench.gui.dbobjects.erd.ErdModel;
import workbench.gui.dbobjects.erd.ErdRelation;
import workbench.gui.dbobjects.erd.ErdTable;

/**
 * The structure of (a part of) a database schema, as it is sent to the AI.
 * <br/>
 * It only contains names and types: tables with their columns and keys, the foreign keys between
 * the tables and views with their columns. Never the data of the tables.
 * <br/>
 * The tables are held in an {@link ErdModel}, which is the same structure that is used for the
 * entity relationship diagram.
 */
public class AiSchema
{
  private final String schemaName;
  private final ErdModel model;
  private final List<ErdTable> views;
  private final List<String> otherObjects;
  private final int omittedObjects;

  /**
   * @param schemaName    the name of the schema (or catalog) the objects belong to, may be null
   * @param model         the tables with their columns and foreign keys
   * @param views         the views with their columns
   * @param otherObjects  names of tables and views that exist, but whose columns are not part of this description
   * @param omittedObjects the number of existing objects that are not even listed by name
   */
  public AiSchema(String schemaName, ErdModel model, List<ErdTable> views, List<String> otherObjects, int omittedObjects)
  {
    this.schemaName = schemaName;
    this.model = model == null ? new ErdModel() : model;
    this.views = views == null ? new ArrayList<>() : new ArrayList<>(views);
    this.otherObjects = otherObjects == null ? new ArrayList<>() : new ArrayList<>(otherObjects);
    this.omittedObjects = omittedObjects;
  }

  public String getSchemaName()
  {
    return schemaName;
  }

  public ErdModel getModel()
  {
    return model;
  }

  public List<ErdTable> getTables()
  {
    return model.getTables();
  }

  public List<ErdRelation> getRelations()
  {
    return model.getRelations();
  }

  public List<ErdTable> getViews()
  {
    return Collections.unmodifiableList(views);
  }

  /**
   * Names of the tables and views that exist in the schema but are listed without columns.
   */
  public List<String> getOtherObjects()
  {
    return Collections.unmodifiableList(otherObjects);
  }

  /**
   * The number of objects that exist in the schema but are not mentioned at all (because there are too many).
   */
  public int getOmittedObjects()
  {
    return omittedObjects;
  }

  public boolean isEmpty()
  {
    return model.isEmpty() && views.isEmpty() && otherObjects.isEmpty();
  }
}
