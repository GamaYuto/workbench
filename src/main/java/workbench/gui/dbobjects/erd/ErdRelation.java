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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A foreign key between two tables of an entity relationship diagram.
 *
 * The "child" is the table that defines the foreign key, the "parent" is the table that is referenced.
 *
 * @see ErdModel
 */
public class ErdRelation
{
  private final String name;
  private final ErdTable child;
  private final ErdTable parent;
  private final List<String> childColumns = new ArrayList<>();
  private final List<String> parentColumns = new ArrayList<>();

  public ErdRelation(String name, ErdTable child, ErdTable parent)
  {
    this.name = name;
    this.child = child;
    this.parent = parent;
  }

  public void addColumns(String childColumn, String parentColumn)
  {
    childColumns.add(childColumn);
    parentColumns.add(parentColumn);
  }

  public String getName()
  {
    return name;
  }

  public ErdTable getChild()
  {
    return child;
  }

  public ErdTable getParent()
  {
    return parent;
  }

  public List<String> getChildColumns()
  {
    return Collections.unmodifiableList(childColumns);
  }

  public List<String> getParentColumns()
  {
    return Collections.unmodifiableList(parentColumns);
  }

  public boolean isSelfReference()
  {
    return child == parent;
  }

  /**
   * Returns a description of the foreign key, e.g. <tt>fk_order_customer: order_item (order_id) -&gt; orders (id)</tt>
   */
  public String getDescription()
  {
    StringBuilder result = new StringBuilder(100);
    if (name != null && !name.isEmpty())
    {
      result.append(name);
      result.append(": ");
    }
    result.append(child.getName());
    result.append(" (").append(String.join(", ", childColumns)).append(")");
    result.append(" -> ");
    result.append(parent.getName());
    result.append(" (").append(String.join(", ", parentColumns)).append(")");
    return result.toString();
  }

  @Override
  public String toString()
  {
    return getDescription();
  }
}
