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

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTree;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.WindowConstants;
import javax.swing.table.DefaultTableModel;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;
import workbench.resource.ResourceMgr;
import workbench.resource.Settings;

import workbench.db.explain.ExplainPlan;
import workbench.db.explain.PlanNode;

import workbench.gui.WbSwingUtilities;
import workbench.gui.components.WbButton;

import workbench.util.StringUtil;
import workbench.util.WbThread;

/**
 * A window that displays the execution plan of a statement as a tree.
 *
 * The left side shows the steps of the plan, the right side all details of the selected step.
 * The steps that cause the biggest part of the effort are highlighted, the most expensive step
 * is selected when a plan is displayed.
 */
public class ExplainPlanWindow
  extends JDialog
{
  /**
   * Retrieves the plan. This is called in a background thread (never on the EDT).
   */
  public interface PlanSource
  {
    ExplainPlan load(String sql, boolean analyze)
      throws Exception;

    /**
     * Cancel the current request (called when the window is closed while a plan is retrieved).
     */
    void cancel();
  }

  private static final String SETTINGS_ID = "workbench.gui.explain.window";

  private final PlanSource source;
  private final String sql;
  private final boolean analyzeAllowed;

  private final JTree tree = new JTree(new DefaultTreeModel(null));
  private final PlanTreeCellRenderer renderer = new PlanTreeCellRenderer();
  private final DefaultTableModel detailsModel = new DefaultTableModel(
    new Object[] { ResourceMgr.getString("LblExplainProperty"), ResourceMgr.getString("LblExplainValue") }, 0)
  {
    @Override
    public boolean isCellEditable(int row, int column)
    {
      return false;
    }
  };
  private final JTable details = new JTable(detailsModel);
  private final JLabel status = new JLabel(" ");
  private final WbButton explainButton = new WbButton(ResourceMgr.getString("LblExplainRun"));
  private final WbButton analyzeButton = new WbButton(ResourceMgr.getString("LblExplainAnalyze"));
  private final WbButton worstButton = new WbButton(ResourceMgr.getString("LblExplainWorst"));
  private final WbButton copyButton = new WbButton(ResourceMgr.getString("LblExplainCopyJson"));
  private final WbButton closeButton = new WbButton(ResourceMgr.getString("LblClose"));

  private ExplainPlan plan;
  private boolean running;

  /**
   * @param owner           the owner of the window (may be null)
   * @param sql             the statement that is explained
   * @param source          retrieves the plan
   * @param analyzeAllowed  if true, the statement may be executed to retrieve the real times
   */
  public ExplainPlanWindow(Frame owner, String sql, PlanSource source, boolean analyzeAllowed)
  {
    super(owner, ResourceMgr.getString("TxtExplainTitle"), false);
    this.sql = sql;
    this.source = source;
    this.analyzeAllowed = analyzeAllowed;
    initComponents();

    if (!Settings.getInstance().restoreWindowSize(this, SETTINGS_ID))
    {
      setSize(1050, 640);
    }
    WbSwingUtilities.center(this, owner);
  }

  private void initComponents()
  {
    setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
    JPanel content = new JPanel(new BorderLayout(0, 6));
    content.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
    setContentPane(content);

    JTextArea sqlText = new JTextArea(StringUtil.trimToEmpty(sql), 4, 80);
    sqlText.setEditable(false);
    sqlText.setLineWrap(true);
    sqlText.setWrapStyleWord(true);
    sqlText.setFont(Settings.getInstance().getEditorFont());
    JScrollPane sqlScroll = new JScrollPane(sqlText);
    sqlScroll.setBorder(BorderFactory.createTitledBorder(ResourceMgr.getString("LblExplainStatement")));
    sqlScroll.setPreferredSize(new Dimension(100, 100));
    content.add(sqlScroll, BorderLayout.NORTH);

    tree.setCellRenderer(renderer);
    tree.setRootVisible(true);
    tree.setShowsRootHandles(true);
    tree.getSelectionModel().setSelectionMode(javax.swing.tree.TreeSelectionModel.SINGLE_TREE_SELECTION);
    tree.addTreeSelectionListener(e -> showDetails(getSelectedNode()));

    details.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    details.setFillsViewportHeight(true);
    details.getColumnModel().getColumn(0).setPreferredWidth(170);
    details.getColumnModel().getColumn(1).setPreferredWidth(330);

    JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(tree), new JScrollPane(details));
    split.setResizeWeight(0.62);
    split.setDividerLocation(620);
    content.add(split, BorderLayout.CENTER);

    JPanel bottom = new JPanel(new BorderLayout(10, 0));
    bottom.add(status, BorderLayout.CENTER);
    JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
    buttons.add(explainButton);
    buttons.add(analyzeButton);
    buttons.add(worstButton);
    buttons.add(copyButton);
    buttons.add(closeButton);
    bottom.add(buttons, BorderLayout.EAST);
    content.add(bottom, BorderLayout.SOUTH);

    explainButton.setToolTipText(ResourceMgr.getDescription("LblExplainRun"));
    analyzeButton.setToolTipText(ResourceMgr.getDescription("LblExplainAnalyze"));
    worstButton.setToolTipText(ResourceMgr.getDescription("LblExplainWorst"));
    analyzeButton.setEnabled(analyzeAllowed);
    worstButton.setEnabled(false);
    copyButton.setEnabled(false);

    explainButton.addActionListener(e -> explain(false));
    analyzeButton.addActionListener(e -> explain(true));
    worstButton.addActionListener(e -> selectMostExpensive());
    copyButton.addActionListener(e -> copyJson());
    closeButton.addActionListener(e -> dispose());

    getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
    getRootPane().setDefaultButton(explainButton);

    addWindowListener(new WindowAdapter()
    {
      @Override
      public void windowClosing(WindowEvent e)
      {
        cancelRunning();
      }
    });
  }

  @Override
  public void dispose()
  {
    cancelRunning();
    Settings.getInstance().storeWindowSize(this, SETTINGS_ID);
    super.dispose();
  }

  private void cancelRunning()
  {
    if (running)
    {
      source.cancel();
    }
  }

  /**
   * Retrieve the plan in a background thread and display it.
   *
   * @param analyze  if true, the statement will be executed
   */
  public void explain(boolean analyze)
  {
    if (running) return;
    if (analyze && !analyzeAllowed) return;

    setRunning(true, ResourceMgr.getString("MsgExplainRunning"));
    WbThread.startVirtualThread("ExplainPlan", () ->
    {
      try
      {
        final ExplainPlan result = source.load(sql, analyze);
        EventQueue.invokeLater(() -> showPlan(result));
      }
      catch (Throwable th)
      {
        LogMgr.logError(new CallerInfo(){}, "Could not retrieve the execution plan", th);
        EventQueue.invokeLater(() -> showError(th));
      }
    });
  }

  private void setRunning(boolean flag, String message)
  {
    running = flag;
    status.setText(message);
    explainButton.setEnabled(!flag);
    analyzeButton.setEnabled(!flag && analyzeAllowed);
    worstButton.setEnabled(!flag && plan != null);
    copyButton.setEnabled(!flag && plan != null);
    setCursor(flag ? java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.WAIT_CURSOR) : java.awt.Cursor.getDefaultCursor());
  }

  private void showError(Throwable error)
  {
    if (!isDisplayable()) return;
    String message = error.getMessage();
    if (StringUtil.isBlank(message)) message = error.getClass().getName();
    setRunning(false, " ");
    WbSwingUtilities.showErrorMessage(this, ResourceMgr.getString("MsgExplainFailed") + "\n\n" + message);
  }

  /**
   * Display the given plan.
   */
  public void showPlan(ExplainPlan newPlan)
  {
    if (!isDisplayable()) return;

    this.plan = newPlan;
    renderer.setPlan(newPlan);
    tree.setModel(new DefaultTreeModel(createTreeNode(newPlan.getRoot())));
    for (int i = 0; i < tree.getRowCount(); i++)
    {
      tree.expandRow(i);
    }
    setRunning(false, buildStatusText(newPlan));
    selectMostExpensive();
    tree.requestFocusInWindow();
  }

  private DefaultMutableTreeNode createTreeNode(PlanNode node)
  {
    DefaultMutableTreeNode result = new DefaultMutableTreeNode(node);
    for (PlanNode child : node.getChildren())
    {
      result.add(createTreeNode(child));
    }
    return result;
  }

  private String buildStatusText(ExplainPlan result)
  {
    StringBuilder text = new StringBuilder();
    Double cost = result.getRoot().getTotalCost();
    if (cost != null)
    {
      text.append(ResourceMgr.getString("LblExplainTotalCost")).append(": ").append(PlanFormat.formatNumber(cost));
    }
    if (result.getPlanningTime() != null)
    {
      if (text.length() > 0) text.append("     ");
      text.append(ResourceMgr.getString("LblExplainPlanning")).append(": ").append(PlanFormat.formatNumber(result.getPlanningTime())).append(" ms");
    }
    if (result.getExecutionTime() != null)
    {
      if (text.length() > 0) text.append("     ");
      text.append(ResourceMgr.getString("LblExplainExecution")).append(": ").append(PlanFormat.formatNumber(result.getExecutionTime())).append(" ms");
    }
    return text.length() == 0 ? " " : text.toString();
  }

  private PlanNode getSelectedNode()
  {
    TreePath path = tree.getSelectionPath();
    if (path == null) return null;
    Object last = path.getLastPathComponent();
    if (last instanceof DefaultMutableTreeNode treeNode && treeNode.getUserObject() instanceof PlanNode node)
    {
      return node;
    }
    return null;
  }

  private void selectMostExpensive()
  {
    if (plan == null) return;
    PlanNode worst = plan.getMostExpensiveNode();
    DefaultMutableTreeNode root = (DefaultMutableTreeNode)tree.getModel().getRoot();
    DefaultMutableTreeNode target = findTreeNode(root, worst);
    if (target != null)
    {
      TreePath path = new TreePath(target.getPath());
      tree.setSelectionPath(path);
      tree.scrollPathToVisible(path);
    }
  }

  private DefaultMutableTreeNode findTreeNode(DefaultMutableTreeNode treeNode, PlanNode node)
  {
    if (treeNode.getUserObject() == node) return treeNode;
    for (int i = 0; i < treeNode.getChildCount(); i++)
    {
      DefaultMutableTreeNode found = findTreeNode((DefaultMutableTreeNode)treeNode.getChildAt(i), node);
      if (found != null) return found;
    }
    return null;
  }

  private void showDetails(PlanNode node)
  {
    detailsModel.setRowCount(0);
    if (node == null || plan == null) return;

    Double ownCost = node.getOwnCost();
    if (ownCost != null)
    {
      detailsModel.addRow(new Object[] { ResourceMgr.getString("LblExplainOwnCost"), PlanFormat.formatNumber(ownCost) });
    }
    Double ownTime = node.getOwnTime();
    if (ownTime != null)
    {
      detailsModel.addRow(new Object[] { ResourceMgr.getString("LblExplainOwnTime"), PlanFormat.formatNumber(ownTime) });
    }
    detailsModel.addRow(new Object[] { ResourceMgr.getString("LblExplainShare"), PlanFormat.formatPercent(plan.getShare(node)) });

    for (Map.Entry<String, Object> property : node.getProperties().entrySet())
    {
      detailsModel.addRow(new Object[] { property.getKey(), PlanFormat.formatValue(property.getValue()) });
    }
  }

  private void copyJson()
  {
    if (plan == null) return;
    Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(plan.getRawPlan()), null);
    status.setText(ResourceMgr.getString("MsgExplainCopied"));
  }
}
