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

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import workbench.resource.ResourceMgr;

import workbench.db.BaseObjectType;
import workbench.db.ColumnIdentifier;
import workbench.db.PackageDefinition;
import workbench.db.ProcedureDefinition;
import workbench.db.ProcedureReader;
import workbench.db.ReaderFactory;
import workbench.db.WbConnection;

import static workbench.gui.dbobjects.objecttree.TreeLoader.*;


public class ProcedureTreeLoader
{

  public void loadProcedures(ObjectTreeNode procListNode, DbObjectTreeModel model, WbConnection connection, TreeLoader loader)
    throws SQLException
  {
    if (procListNode == null) return;
    ProcedureReader procReader = ReaderFactory.getProcedureReader(connection.getMetadata());
    ObjectTreeNode parent = procListNode.getParent();
    String schemaName = parent.getName();
    String catalog = null;
    ObjectTreeNode grandParent = parent.getParent();

    if (parent.isCatalogNode())
    {
      // this is for stupid MySQL that pretends catalogs are schemas
      schemaName = null;
      catalog = parent.getName();
    }
    else
    {
      schemaName = parent.getName();
      catalog = null;
    }

    if (grandParent != null && grandParent.isCatalogNode())
    {
      catalog = grandParent.getName();
    }

    List<ProcedureDefinition> procedures = procReader.getProcedureList(catalog, schemaName, null);

    Map<String, List<ProcedureDefinition>> procs = getPackageProcedures(procedures);
    for (Map.Entry<String, List<ProcedureDefinition>> entry : procs.entrySet())
    {
      PackageDefinition pkg = new PackageDefinition(schemaName, entry.getKey());
      ObjectTreeNode pkgNode = new ObjectTreeNode(pkg);
      pkgNode.setNodeType(TreeLoader.TYPE_PACKAGE_NODE);
      pkgNode.setAllowsChildren(true);
      for (ProcedureDefinition proc : entry.getValue())
      {
        ObjectTreeNode node = new ObjectTreeNode(proc);
        addParameterNodes(connection, node, proc);
        node.setChildrenLoaded(false);
        pkgNode.add(node);
      }
      pkgNode.setChildrenLoaded(true);
      loader.addDependencyNodes(pkgNode);
      procListNode.add(pkgNode);
    }

    Map<String, List<ProcedureDefinition>> types = getTypeMethods(procedures);
    for (Map.Entry<String, List<ProcedureDefinition>> entry : types.entrySet())
    {
      BaseObjectType typeDbo = new BaseObjectType(schemaName, entry.getKey());
      ObjectTreeNode pkgNode = new ObjectTreeNode(typeDbo);
      pkgNode.setAllowsChildren(true);
      for (ProcedureDefinition proc : entry.getValue())
      {
        ObjectTreeNode procNode = new ObjectTreeNode(proc);
        addParameterNodes(connection, procNode, proc);
        procNode.setChildrenLoaded(true);
        pkgNode.add(procNode);
      }
      pkgNode.setChildrenLoaded(true);
      loader.addDependencyNodes(pkgNode);
      procListNode.add(pkgNode);
    }

    for (ProcedureDefinition proc : procedures)
    {
      if (!proc.isPackageProcedure() && !proc.isOracleObjectType())
      {
        ObjectTreeNode node = new ObjectTreeNode(proc);
        addParameterNodes(connection, node, proc);
        loader.addDependencyNodes(node);
        node.setChildrenLoaded(true);
        procListNode.add(node);
      }
    }
    procListNode.setChildrenLoaded(true);
    model.nodeStructureChanged(procListNode);
  }

  private void addParameterNodes(WbConnection conn, ObjectTreeNode procNode, ProcedureDefinition proc)
  {
    addParameterNode(procNode);
    if (proc.returnsResult() || conn.getDbSettings().supportsProcedureResults())
    {
      addResultNode(procNode);
    }
  }

  public boolean loadResult(WbConnection connection, ObjectTreeNode resultListNode)
  {
    ObjectTreeNode procNode = resultListNode.getParent();
    ProcedureDefinition proc = (ProcedureDefinition)procNode.getDbObject();
    if (proc == null) return false;

    List<ColumnIdentifier> parameters = proc.getParameters(connection);
    int resultCols = 0;
    for (ColumnIdentifier col : parameters)
    {
      String mode = col.getArgumentMode();
      if ("RETURN".equals(mode) || "RESULTSET".equalsIgnoreCase(mode))
      {
        ObjectTreeNode p = new ObjectTreeNode(col);
        p.setNodeType(TYPE_PROC_PARAMETER);
        p.setAllowsChildren(false);
        p.setChildrenLoaded(true);
        resultListNode.add(p);
        resultCols++;
      }
    }

    if (resultCols == 0 && proc.getReturnType() != null)
    {
      ColumnIdentifier c = new ColumnIdentifier("");
      c.setArgumentMode("RESULT");
      c.setDbmsType(proc.getReturnType());
      ObjectTreeNode p = new ObjectTreeNode(c);
      p.setNodeType(TYPE_PROC_PARAMETER);
      p.setAllowsChildren(false);
      p.setChildrenLoaded(true);
      resultListNode.add(p);
    }
    resultListNode.setChildrenLoaded(true);
    return true;
  }

  public boolean loadParameters(WbConnection connection, ObjectTreeNode parameterListNode)
  {
    ObjectTreeNode procNode = parameterListNode.getParent();
    ProcedureDefinition proc = (ProcedureDefinition)procNode.getDbObject();
    if (proc == null) return false;

    List<ColumnIdentifier> parameters = proc.getParameters(connection);
    int paramCount = 0;
    for (ColumnIdentifier col : parameters)
    {
      String mode = col.getArgumentMode();
      if (mode != null && mode.startsWith("IN"))
      {
        ObjectTreeNode p = new ObjectTreeNode(col);
        p.setNodeType(TYPE_PROC_PARAMETER);
        p.setAllowsChildren(false);
        p.setChildrenLoaded(true);
        parameterListNode.add(p);
        paramCount ++;
      }
    }
    parameterListNode.setChildrenLoaded(true);
    return paramCount > 0;
  }

  private void addParameterNode(ObjectTreeNode procNode)
  {
    ObjectTreeNode node = new ObjectTreeNode(ResourceMgr.getString("TxtDbExpProcParams"), TreeLoader.TYPE_PARAMETER_LIST);
    procNode.setAllowsChildren(true);
    procNode.add(node);
  }

  private void addResultNode(ObjectTreeNode procNode)
  {
    ObjectTreeNode node = new ObjectTreeNode(ResourceMgr.getString("TxtDbExpProcResult"), TreeLoader.TYPE_PROC_RESULTS);
    procNode.setAllowsChildren(true);
    procNode.add(node);
  }

  private Map<String, List<ProcedureDefinition>> getTypeMethods(List<ProcedureDefinition> allProcs)
  {
     Map<String, List<ProcedureDefinition>> packages = new TreeMap<>();
     for (ProcedureDefinition def : allProcs)
     {
       if (def.isOracleObjectType())
       {
         List<ProcedureDefinition> procList = packages.get(def.getPackageName());
         if (procList == null)
         {
           procList = new ArrayList<>();
           packages.put(def.getPackageName(), procList);
         }
         procList.add(def);
       }
     }
     return packages;
  }

  private Map<String, List<ProcedureDefinition>> getPackageProcedures(List<ProcedureDefinition> allProcs)
  {
     Map<String, List<ProcedureDefinition>> packages = new TreeMap<>();
     for (ProcedureDefinition def : allProcs)
     {
       if (def.isPackageProcedure())
       {
         List<ProcedureDefinition> procList = packages.get(def.getPackageName());
         if (procList == null)
         {
           procList = new ArrayList<>();
           packages.put(def.getPackageName(), procList);
         }
         procList.add(def);
       }
     }
     return packages;
  }
}
