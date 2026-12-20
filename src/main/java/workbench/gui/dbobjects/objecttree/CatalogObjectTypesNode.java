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
package workbench.gui.dbobjects.objecttree;

import java.util.Set;

import workbench.resource.ResourceMgr;

import workbench.db.DbMetadata;
import workbench.db.DbObject;
import workbench.db.DbSettings;
import workbench.db.WbConnection;

import workbench.util.CollectionUtil;


public class CatalogObjectTypesNode
    extends ObjectTreeNode
{
  private final Set<String> typesToShow = CollectionUtil.caseInsensitiveSet();

  public CatalogObjectTypesNode(Set<String> showTypes)
  {
    super(ResourceMgr.getString("LblGlobalObjects"), TreeLoader.TYPE_GLOBAL);
    setAllowsChildren(true);
    setTypesToShow(showTypes);
  }

  public void setTypesToShow(Set<String> showTypes)
  {
    typesToShow.clear();
    typesToShow.addAll(showTypes);
  }

  @Override
  public boolean loadChildren(WbConnection connection, TreeLoader loader)
  {
    if (connection == null) return false;
    DbSettings dbs = connection.getDbSettings();
    if (dbs == null) return false;
    DbMetadata meta = connection.getMetadata();
    if (meta == null) return false;

    Set<String> types = dbs.getCatalogLevelTypes();
    if (CollectionUtil.isEmpty(types)) return false;

    ObjectTreeNode parentNode = getParent();
    if (parentNode == null) return false;

    DbObject catalog = (DbObject)parentNode.getUserObject();
    if (catalog == null) return false;
    String catalogName = catalog.getObjectName();

    for (String type : types)
    {
      if (typesToShow.isEmpty() || typesToShow.contains(type))
      {
        CatalogObjectNode node = new CatalogObjectNode(catalogName, type);
        add(node);
      }
    }
    setChildrenLoaded(true);
    return true;
  }
}
