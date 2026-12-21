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
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Calculates the position of the tables of an {@link ErdModel}.
 *
 * Tables that are referenced by foreign keys are placed above the tables that reference them
 * (a "layered" layout). The order of the tables inside a layer is optimized to reduce the number
 * of crossing lines. Groups of tables that are not connected to each other are laid out
 * independently and are then packed next to each other.
 *
 * The size of all tables must have been set before {@link #layout(ErdModel)} is called.
 * The layout is deterministic: the same model always produces the same positions.
 */
public class ErdLayout
{
  /**
   * The distance between the upper left corner of the diagram and the first table,
   * so that the shadow and the border of the first tables are not cut off.
   */
  public static final double ORIGIN = 24;

  private static final int SWEEPS = 4;

  private final double horizontalGap;
  private final double verticalGap;

  public ErdLayout()
  {
    this(50, 60);
  }

  public ErdLayout(double horizontalGap, double verticalGap)
  {
    this.horizontalGap = horizontalGap;
    this.verticalGap = verticalGap;
  }

  public void layout(ErdModel model)
  {
    List<ErdTable> tables = model.getTables();
    if (tables.isEmpty()) return;

    Map<ErdTable, Set<ErdTable>> parents = new HashMap<>();
    Map<ErdTable, Set<ErdTable>> children = new HashMap<>();
    for (ErdTable table : tables)
    {
      parents.put(table, new LinkedHashSet<>());
      children.put(table, new LinkedHashSet<>());
    }

    for (ErdRelation rel : model.getRelations())
    {
      // a self referencing table does not influence the layers
      if (rel.isSelfReference()) continue;
      parents.get(rel.getChild()).add(rel.getParent());
      children.get(rel.getParent()).add(rel.getChild());
    }

    List<Block> blocks = new ArrayList<>();
    for (List<ErdTable> component : findComponents(tables, parents, children))
    {
      blocks.add(layoutComponent(component, parents, children));
    }

    // large groups first, the unconnected single tables end up at the end
    blocks.sort(Comparator.comparingInt((Block b) -> b.tables.size()).reversed());
    pack(blocks);
  }

  private List<List<ErdTable>> findComponents(List<ErdTable> tables, Map<ErdTable, Set<ErdTable>> parents, Map<ErdTable, Set<ErdTable>> children)
  {
    List<List<ErdTable>> result = new ArrayList<>();
    Set<ErdTable> visited = new LinkedHashSet<>();
    for (ErdTable start : tables)
    {
      if (visited.contains(start)) continue;

      List<ErdTable> component = new ArrayList<>();
      List<ErdTable> queue = new ArrayList<>();
      queue.add(start);
      visited.add(start);
      for (int i=0; i < queue.size(); i++)
      {
        ErdTable current = queue.get(i);
        component.add(current);
        for (ErdTable next : parents.get(current))
        {
          if (visited.add(next)) queue.add(next);
        }
        for (ErdTable next : children.get(current))
        {
          if (visited.add(next)) queue.add(next);
        }
      }
      result.add(component);
    }
    return result;
  }

  /**
   * Layout a group of connected tables. The tables are positioned relative to 0,0.
   */
  private Block layoutComponent(List<ErdTable> component, Map<ErdTable, Set<ErdTable>> parents, Map<ErdTable, Set<ErdTable>> children)
  {
    Map<ErdTable, Integer> depth = new HashMap<>();
    Map<ErdTable, Integer> state = new HashMap<>();
    int maxLayer = 0;
    for (ErdTable table : component)
    {
      maxLayer = Math.max(maxLayer, calculateDepth(table, parents, depth, state));
    }

    List<List<ErdTable>> layers = new ArrayList<>();
    for (int i=0; i <= maxLayer; i++)
    {
      layers.add(new ArrayList<>());
    }
    for (ErdTable table : component)
    {
      layers.get(depth.get(table)).add(table);
    }

    // reduce the crossings between the lines
    for (int sweep = 0; sweep < SWEEPS; sweep++)
    {
      for (int i=1; i < layers.size(); i++)
      {
        sortByNeighbors(layers.get(i), layers.get(i - 1), parents);
      }
      for (int i=layers.size() - 2; i >= 0; i--)
      {
        sortByNeighbors(layers.get(i), layers.get(i + 1), children);
      }
    }

    double[] rowWidth = new double[layers.size()];
    double maxWidth = 0;
    for (int i=0; i < layers.size(); i++)
    {
      List<ErdTable> layer = layers.get(i);
      double w = 0;
      for (ErdTable table : layer)
      {
        w += table.getWidth();
      }
      w += Math.max(0, layer.size() - 1) * horizontalGap;
      rowWidth[i] = w;
      maxWidth = Math.max(maxWidth, w);
    }

    double y = 0;
    for (int i=0; i < layers.size(); i++)
    {
      double x = (maxWidth - rowWidth[i]) / 2;
      double rowHeight = 0;
      for (ErdTable table : layers.get(i))
      {
        table.setLocation(x, y);
        x += table.getWidth() + horizontalGap;
        rowHeight = Math.max(rowHeight, table.getHeight());
      }
      y += rowHeight + verticalGap;
    }

    double height = Math.max(0, y - verticalGap);
    return new Block(component, maxWidth, height);
  }

  /**
   * The depth of a table is the length of the longest path to a table that does not reference any other table.
   * Circular references are broken at the point where the cycle is detected.
   */
  private int calculateDepth(ErdTable table, Map<ErdTable, Set<ErdTable>> parents, Map<ErdTable, Integer> depth, Map<ErdTable, Integer> state)
  {
    Integer current = state.get(table);
    if (current != null && current == 2) return depth.get(table);

    state.put(table, 1);
    int result = 0;
    for (ErdTable parent : parents.get(table))
    {
      Integer parentState = state.get(parent);
      if (parentState != null && parentState == 1) continue;
      result = Math.max(result, calculateDepth(parent, parents, depth, state) + 1);
    }
    state.put(table, 2);
    depth.put(table, result);
    return result;
  }

  private void sortByNeighbors(List<ErdTable> layer, List<ErdTable> fixedLayer, Map<ErdTable, Set<ErdTable>> neighbors)
  {
    Map<ErdTable, Double> barycenter = new HashMap<>();
    for (int i=0; i < layer.size(); i++)
    {
      ErdTable table = layer.get(i);
      double sum = 0;
      int count = 0;
      for (ErdTable neighbor : neighbors.get(table))
      {
        int index = fixedLayer.indexOf(neighbor);
        if (index < 0) continue;
        sum += index;
        count++;
      }
      // tables without a neighbor in the other layer keep their relative position
      barycenter.put(table, count == 0 ? (double)i : sum / count);
    }
    // List.sort() is stable, so tables with the same value keep their order
    layer.sort(Comparator.comparingDouble(barycenter::get));
  }

  /**
   * Place the blocks next to each other, in rows that are about 1.6 times wider than high.
   */
  private void pack(List<Block> blocks)
  {
    double area = 0;
    double widest = 0;
    for (Block block : blocks)
    {
      area += (block.width + horizontalGap) * (block.height + verticalGap);
      widest = Math.max(widest, block.width);
    }
    double targetWidth = Math.max(widest, Math.sqrt(area) * 1.6);

    double x = ORIGIN;
    double y = ORIGIN;
    double rowHeight = 0;
    for (Block block : blocks)
    {
      if (x > ORIGIN && x - ORIGIN + block.width > targetWidth)
      {
        x = ORIGIN;
        y += rowHeight + verticalGap * 1.5;
        rowHeight = 0;
      }
      for (ErdTable table : block.tables)
      {
        table.setLocation(table.getX() + x, table.getY() + y);
      }
      x += block.width + horizontalGap * 1.5;
      rowHeight = Math.max(rowHeight, block.height);
    }
  }

  private static class Block
  {
    final List<ErdTable> tables;
    final double width;
    final double height;

    Block(List<ErdTable> tables, double width, double height)
    {
      this.tables = tables;
      this.width = width;
      this.height = height;
    }
  }
}
