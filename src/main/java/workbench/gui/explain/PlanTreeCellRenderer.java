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
package workbench.gui.explain;

import java.awt.Color;
import java.awt.Component;

import javax.swing.JTree;
import javax.swing.UIManager;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;

import workbench.resource.ResourceMgr;

import workbench.db.explain.ExplainPlan;
import workbench.db.explain.PlanNode;

/**
 * Displays a node of an execution plan: the description of the step, its cost (or time) and the
 * share of the whole statement that is caused by this step.
 *
 * Steps that are responsible for a big part of the effort are highlighted.
 */
public class PlanTreeCellRenderer
  extends DefaultTreeCellRenderer
{
  /** Steps with at least this share are displayed in the "warning" color */
  public static final double SHARE_WARNING = 0.20;

  /** Steps with at least this share are displayed in the "critical" color */
  public static final double SHARE_CRITICAL = 0.50;

  // The spacing must be inside of the colored element, otherwise it is swallowed by the HTML renderer
  private static final String SPACE = "&nbsp;&nbsp;&nbsp;";

  private ExplainPlan plan;

  public void setPlan(ExplainPlan plan)
  {
    this.plan = plan;
  }

  @Override
  public Component getTreeCellRendererComponent(JTree tree, Object value, boolean selected, boolean expanded, boolean leaf, int row, boolean hasFocus)
  {
    super.getTreeCellRendererComponent(tree, value, selected, expanded, leaf, row, hasFocus);
    if (value instanceof DefaultMutableTreeNode treeNode && treeNode.getUserObject() instanceof PlanNode node && plan != null)
    {
      setText(buildHtml(node, selected));
      setIcon(null);
    }
    return this;
  }

  private String buildHtml(PlanNode node, boolean selected)
  {
    double share = plan.getShare(node);

    StringBuilder html = new StringBuilder(200);
    html.append("<html><b>").append(escape(node.getDescription())).append("</b>");

    String details = buildDetails(node);
    if (details.length() > 0)
    {
      appendColored(html, SPACE + details, getSecondaryColor(), selected);
    }

    if (share >= 0.01)
    {
      String percent = SPACE + "<b>" + Math.round(share * 100) + "%</b>";
      appendColored(html, percent, getShareColor(share), selected);
    }
    html.append("</html>");
    return html.toString();
  }

  private String buildDetails(PlanNode node)
  {
    StringBuilder result = new StringBuilder();
    String rowsLabel = ResourceMgr.getString("LblExplainRows");

    if (plan.hasActualValues())
    {
      Double time = node.getTotalTime();
      if (time != null)
      {
        result.append(PlanFormat.formatNumber(time)).append(" ms");
      }
      Double actualRows = node.getActualRows();
      Double loops = node.getActualLoops();
      if (actualRows != null)
      {
        double rows = loops == null ? actualRows : actualRows * loops;
        if (result.length() > 0) result.append(" \u00b7 ");
        result.append(PlanFormat.formatNumber(rows)).append(' ').append(rowsLabel);
      }
    }
    else
    {
      Double cost = node.getTotalCost();
      if (cost != null)
      {
        result.append(ResourceMgr.getString("LblExplainCost")).append(' ').append(PlanFormat.formatNumber(cost));
      }
      Double rows = node.getPlanRows();
      if (rows != null)
      {
        if (result.length() > 0) result.append(" \u00b7 ");
        result.append(PlanFormat.formatNumber(rows)).append(' ').append(rowsLabel);
      }
    }
    return escape(result.toString());
  }

  private void appendColored(StringBuilder html, String text, Color color, boolean selected)
  {
    // The color of a selected row is controlled by the look and feel (the background of a selected row is dark)
    if (selected || color == null)
    {
      html.append(text);
    }
    else
    {
      html.append("<font color=\"").append(toHex(color)).append("\">").append(text).append("</font>");
    }
  }

  private Color getShareColor(double share)
  {
    if (share >= SHARE_CRITICAL) return new Color(0xD3, 0x2F, 0x2F);
    if (share >= SHARE_WARNING) return new Color(0xE6, 0x7E, 0x00);
    return getSecondaryColor();
  }

  private Color getSecondaryColor()
  {
    Color c = UIManager.getColor("Label.disabledForeground");
    return c == null ? Color.GRAY : c;
  }

  private static String toHex(Color c)
  {
    return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
  }

  private static String escape(String text)
  {
    return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }
}
