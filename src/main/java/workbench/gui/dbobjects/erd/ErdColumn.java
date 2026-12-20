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

/**
 * A column of a table in an entity relationship diagram.
 *
 * @see ErdTable
 */
public class ErdColumn
{
  private final String name;
  private final String type;
  private final boolean primaryKey;
  private boolean foreignKey;

  public ErdColumn(String name, String type, boolean primaryKey)
  {
    this.name = name;
    this.type = type == null ? "" : type;
    this.primaryKey = primaryKey;
  }

  public String getName()
  {
    return name;
  }

  public String getType()
  {
    return type;
  }

  public boolean isPrimaryKey()
  {
    return primaryKey;
  }

  public boolean isForeignKey()
  {
    return foreignKey;
  }

  public void setForeignKey(boolean flag)
  {
    this.foreignKey = flag;
  }

  /**
   * Returns true if the column is part of the primary key or of a foreign key.
   */
  public boolean isKeyColumn()
  {
    return primaryKey || foreignKey;
  }

  @Override
  public String toString()
  {
    return name;
  }
}
