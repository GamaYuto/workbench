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
import java.util.List;
import java.util.Locale;

/**
 * A table in an entity relationship diagram.
 *
 * The position and the size are stored in "model" coordinates, that is without any zoom applied.
 *
 * @see ErdModel
 */
public class ErdTable
{
  private final String key;
  private final String name;
  private final String qualifiedName;
  private final List<ErdColumn> columns = new ArrayList<>();
  private final boolean external;

  private double x;
  private double y;
  private double width;
  private double height;

  /**
   * @param key            the unique key of the table, see {@link #createKey(String, String, String)}
   * @param name           the name to be displayed in the header of the table
   * @param qualifiedName  the name including catalog and schema (used for tooltips)
   * @param external       true if the table is only part of the diagram because another table references it
   */
  public ErdTable(String key, String name, String qualifiedName, boolean external)
  {
    this.key = key;
    this.name = name;
    this.qualifiedName = qualifiedName;
    this.external = external;
  }

  /**
   * Creates the key that identifies a table independent of the case in which the names were passed.
   *
   * The catalog is only part of the key if there is no schema (e.g. for MySQL). If a schema is available,
   * different drivers report the catalog inconsistently (sometimes as null, sometimes with the database name)
   * and a foreign key can not reference a table in a different database anyway.
   */
  public static String createKey(String catalog, String schema, String table)
  {
    String schemaKey = normalize(schema);
    String catalogKey = schemaKey.isEmpty() ? normalize(catalog) : "";
    return catalogKey + "|" + schemaKey + "|" + normalize(table);
  }

  private static String normalize(String name)
  {
    return name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
  }

  public String getKey()
  {
    return key;
  }

  public String getName()
  {
    return name;
  }

  public String getQualifiedName()
  {
    return qualifiedName;
  }

  /**
   * Returns true if the table was not requested explicitly, but was added because a table in the diagram references it.
   */
  public boolean isExternal()
  {
    return external;
  }

  public void addColumn(ErdColumn column)
  {
    columns.add(column);
  }

  public List<ErdColumn> getColumns()
  {
    return Collections.unmodifiableList(columns);
  }

  public ErdColumn findColumn(String columnName)
  {
    int index = indexOfColumn(columnName);
    return index < 0 ? null : columns.get(index);
  }

  public int indexOfColumn(String columnName)
  {
    if (columnName == null) return -1;
    for (int i=0; i < columns.size(); i++)
    {
      if (columns.get(i).getName().equalsIgnoreCase(columnName)) return i;
    }
    return -1;
  }

  public double getX()
  {
    return x;
  }

  public double getY()
  {
    return y;
  }

  public double getWidth()
  {
    return width;
  }

  public double getHeight()
  {
    return height;
  }

  public void setLocation(double newX, double newY)
  {
    this.x = newX;
    this.y = newY;
  }

  public void setSize(double newWidth, double newHeight)
  {
    this.width = newWidth;
    this.height = newHeight;
  }

  public double getCenterX()
  {
    return x + width / 2;
  }

  public double getCenterY()
  {
    return y + height / 2;
  }

  public Rectangle2D getBounds()
  {
    return new Rectangle2D.Double(x, y, width, height);
  }

  @Override
  public String toString()
  {
    return name;
  }
}
