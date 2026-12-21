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

import workbench.gui.dbobjects.erd.ErdColumn;
import workbench.gui.dbobjects.erd.ErdRelation;
import workbench.gui.dbobjects.erd.ErdTable;

import workbench.util.StringUtil;

/**
 * Writes an {@link AiSchema} as compact text.
 * <br/>
 * Example:
 * <pre>
 * TABLES:
 * cliente(id integer PK, nombre varchar(60), ciudad varchar(40))
 * pedido(id integer PK, cliente_id integer FK, fecha date)
 *
 * FOREIGN KEYS:
 * pedido.cliente_id -&gt; cliente.id
 * </pre>
 * If the text gets longer than the allowed size, the level of detail is reduced step by step:
 * first the data types are left out, then only the key columns of each table are listed.
 */
public class SchemaDescriber
{
  /** About 15000 tokens, which is small enough for every model. */
  public static final int DEFAULT_MAX_CHARS = 60000;

  private enum Detail
  {
    FULL,
    NO_TYPES,
    KEYS_ONLY
  }

  private SchemaDescriber()
  {
  }

  public static String describe(AiSchema schema)
  {
    return describe(schema, DEFAULT_MAX_CHARS);
  }

  public static String describe(AiSchema schema, int maxChars)
  {
    String text = "";
    for (Detail detail : Detail.values())
    {
      text = build(schema, detail);
      if (text.length() <= maxChars) return text;
    }
    return truncate(text, maxChars);
  }

  private static String truncate(String text, int maxChars)
  {
    String note = "\n... (the rest of the schema was left out because it is too large)\n";
    int end = Math.max(0, maxChars - note.length());
    int eol = text.lastIndexOf('\n', end);
    if (eol > 0) end = eol;
    return text.substring(0, end) + note;
  }

  private static String build(AiSchema schema, Detail detail)
  {
    StringBuilder result = new StringBuilder(2000);
    if (!StringUtil.isBlank(schema.getSchemaName()))
    {
      result.append("Schema: ").append(schema.getSchemaName()).append("\n\n");
    }

    List<ErdTable> tables = schema.getTables();
    if (!tables.isEmpty())
    {
      result.append("TABLES");
      result.append(detail == Detail.KEYS_ONLY ? " (key columns only):\n" : ":\n");
      for (ErdTable table : tables)
      {
        appendTable(result, table, detail);
      }
      result.append('\n');
    }

    List<ErdRelation> relations = schema.getRelations();
    if (!relations.isEmpty())
    {
      result.append("FOREIGN KEYS:\n");
      for (ErdRelation relation : relations)
      {
        appendRelation(result, relation);
      }
      result.append('\n');
    }

    List<ErdTable> views = schema.getViews();
    if (!views.isEmpty())
    {
      result.append("VIEWS");
      result.append(detail == Detail.KEYS_ONLY ? " (names only):\n" : ":\n");
      for (ErdTable view : views)
      {
        if (detail == Detail.KEYS_ONLY)
        {
          result.append(view.getQualifiedName()).append('\n');
        }
        else
        {
          appendTable(result, view, detail);
        }
      }
      result.append('\n');
    }

    appendOthers(result, schema);
    return result.toString();
  }

  private static void appendTable(StringBuilder result, ErdTable table, Detail detail)
  {
    result.append(table.getQualifiedName()).append('(');
    boolean first = true;
    for (ErdColumn col : table.getColumns())
    {
      if (detail == Detail.KEYS_ONLY && !col.isKeyColumn()) continue;
      if (!first) result.append(", ");
      first = false;

      result.append(col.getName());
      if (detail == Detail.FULL && !StringUtil.isBlank(col.getType()))
      {
        result.append(' ').append(col.getType());
      }
      if (col.isPrimaryKey()) result.append(" PK");
      if (col.isForeignKey()) result.append(" FK");
    }
    result.append(")\n");
  }

  private static void appendRelation(StringBuilder result, ErdRelation relation)
  {
    List<String> childColumns = relation.getChildColumns();
    List<String> parentColumns = relation.getParentColumns();
    String child = relation.getChild().getQualifiedName();
    String parent = relation.getParent().getQualifiedName();

    if (childColumns.size() == 1 && parentColumns.size() == 1)
    {
      result.append(child).append('.').append(childColumns.get(0));
      result.append(" -> ");
      result.append(parent).append('.').append(parentColumns.get(0));
    }
    else
    {
      result.append(child).append('(').append(String.join(", ", childColumns)).append(')');
      result.append(" -> ");
      result.append(parent).append('(').append(String.join(", ", parentColumns)).append(')');
    }
    result.append('\n');
  }

  private static void appendOthers(StringBuilder result, AiSchema schema)
  {
    List<String> others = schema.getOtherObjects();
    if (others.isEmpty() && schema.getOmittedObjects() <= 0) return;

    result.append("OTHER TABLES AND VIEWS (they exist, but their columns are not listed):\n");
    result.append(String.join(", ", others));
    if (schema.getOmittedObjects() > 0)
    {
      if (!others.isEmpty()) result.append(", ");
      result.append("and ").append(schema.getOmittedObjects()).append(" more");
    }
    result.append('\n');
  }
}
