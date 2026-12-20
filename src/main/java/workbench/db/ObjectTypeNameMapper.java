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
package workbench.db;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import workbench.util.CollectionUtil;
import workbench.util.StringUtil;

/**
 * A class to map object type names returned by a driver to another type.
 *
 * One use case is mapping H2's "BASE TABLE" to table, the other mapping
 * Postgres's "PARTITIONED TABLE" to "TABLE as well.
 *
 * The mapper is initialized by the list defined through {@link DbSettings#getObjectTypeNameMap()}.
 *
 */
public class ObjectTypeNameMapper
{
  private final Map<String, String> internalToReplacement = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
  private final Map<String, String> replacementToInternal = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
  private final Set<String> partitionedTableTypes = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

  public ObjectTypeNameMapper(DbSettings dbs)
  {
    this(dbs.getObjectTypeNameMap());
    partitionedTableTypes.addAll(dbs.getListProperty("partitioned.table.types"));
  }

  public ObjectTypeNameMapper(List<String> typeMap)
  {
    if (typeMap != null)
    {
      for (String entry : typeMap)
      {
        if (StringUtil.isBlank(entry)) continue;
        String[] names = entry.trim().split(":");
        if (StringUtil.isNoneBlank(names) && names.length == 2)
        {
          internalToReplacement.put(names[0], names[1].toUpperCase());
          replacementToInternal.put(names[1], names[0].toUpperCase());
        }
      }
    }
  }

  public boolean isPartitionedTableType(String typeName)
  {
    if (StringUtil.isBlank(typeName)) return false;
    return partitionedTableTypes.contains(typeName);
  }

  public String mapInternalNameToSQL(String internalName)
  {
    return internalToReplacement.getOrDefault(internalName, internalName);
  }

  public String[] adjustRetrievalTypes(String[] types)
  {
    if (this.internalToReplacement.isEmpty() || types == null) return types;
    List<String> toAdd = new ArrayList<>();

    for (String type : types)
    {
      if (replacementToInternal.containsKey(type))
      {
        toAdd.add(replacementToInternal.get(type));
      }
    }
    types = CollectionUtil.addElements(types, toAdd);
    return types;
  }

}
