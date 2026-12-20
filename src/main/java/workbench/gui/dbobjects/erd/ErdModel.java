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
package workbench.gui.dbobjects.erd;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The tables and the foreign keys displayed in an entity relationship diagram.
 *
 * This class does not depend on any GUI component, so the layout can be tested without a display.
 *
 * @see ErdModelBuilder
 * @see ErdLayout
 */
public class ErdModel
{
  private final Map<String, ErdTable> tables = new LinkedHashMap<>();
  private final List<ErdRelation> relations = new ArrayList<>();

  public void addTable(ErdTable table)
  {
    tables.put(table.getKey(), table);
  }

  public ErdTable findTable(String key)
  {
    return tables.get(key);
  }

  public List<ErdTable> getTables()
  {
    return Collections.unmodifiableList(new ArrayList<>(tables.values()));
  }

  public void addRelation(ErdRelation relation)
  {
    relations.add(relation);

    // mark the columns as foreign key columns
    for (String col : relation.getChildColumns())
    {
      ErdColumn column = relation.getChild().findColumn(col);
      if (column != null) column.setForeignKey(true);
    }
  }

  public List<ErdRelation> getRelations()
  {
    return Collections.unmodifiableList(relations);
  }

  public boolean isEmpty()
  {
    return tables.isEmpty();
  }

  /**
   * Returns the relations that start or end at the given table.
   */
  public List<ErdRelation> getRelations(ErdTable table)
  {
    List<ErdRelation> result = new ArrayList<>();
    for (ErdRelation rel : relations)
    {
      if (rel.getChild() == table || rel.getParent() == table) result.add(rel);
    }
    return result;
  }

  /**
   * Returns the bounding box of all tables, or an empty rectangle if there are no tables.
   */
  public Rectangle2D getBounds()
  {
    Rectangle2D result = null;
    for (ErdTable table : tables.values())
    {
      if (result == null)
      {
        result = table.getBounds();
      }
      else
      {
        result.add(table.getBounds());
      }
    }
    return result == null ? new Rectangle2D.Double() : result;
  }
}
