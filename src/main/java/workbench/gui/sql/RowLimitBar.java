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
package workbench.gui.sql;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Insets;
import java.text.NumberFormat;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.UIManager;
import javax.swing.border.Border;

import workbench.resource.ResourceMgr;

/**
 * A small bar shown below a result when the row limit ("Max. Rows") was reached.
 *
 * <p>It tells the user that more rows might be available and offers to load more rows
 * (the limit is increased by the original limit) or all rows.</p>
 */
public class RowLimitBar
  extends JPanel
{
  private final JLabel message = new JLabel();
  private final JButton loadMore = new JButton();
  private final JButton loadAll = new JButton();
  private LoadMoreHandler handler;
  private DwPanel panel;
  private int currentLimit;

  public RowLimitBar()
  {
    super(new BorderLayout(8, 0));

    Color line = UIManager.getColor("Component.borderColor");
    if (line == null) line = UIManager.getColor("Separator.foreground");
    Border top = line == null ? BorderFactory.createEmptyBorder(1, 0, 0, 0) : BorderFactory.createMatteBorder(1, 0, 0, 0, line);
    setBorder(BorderFactory.createCompoundBorder(top, BorderFactory.createEmptyBorder(4, 10, 4, 6)));

    Color accent = UIManager.getColor("Component.accentColor");
    if (accent == null) accent = UIManager.getColor("Component.focusColor");
    Color base = UIManager.getColor("Panel.background");
    if (accent != null && base != null)
    {
      setBackground(mix(base, accent, 0.15));
    }

    add(message, BorderLayout.CENTER);

    JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
    buttons.setOpaque(false);
    styleButton(loadMore);
    styleButton(loadAll);
    buttons.add(loadMore);
    buttons.add(loadAll);
    add(buttons, BorderLayout.EAST);

    loadMore.addActionListener(e -> reload(nextLimit(currentLimit)));
    loadAll.addActionListener(e -> reload(0));
    setVisible(false);
  }

  private static void styleButton(JButton button)
  {
    // a bit smaller than a normal button, so the bar does not take too much space
    button.putClientProperty("JComponent.sizeVariant", "small");
    button.setMargin(new Insets(1, 8, 1, 8));
    button.setFocusable(false);
  }

  private static Color mix(Color a, Color b, double factor)
  {
    int r = (int)Math.round(a.getRed() * (1 - factor) + b.getRed() * factor);
    int g = (int)Math.round(a.getGreen() * (1 - factor) + b.getGreen() * factor);
    int bl = (int)Math.round(a.getBlue() * (1 - factor) + b.getBlue() * factor);
    return new Color(r, g, bl);
  }

  /**
   * The new limit when "load more" is clicked: the current limit is doubled.
   */
  static int nextLimit(int currentLimit)
  {
    if (currentLimit <= 0) return 0;
    long next = (long)currentLimit * 2;
    return next > Integer.MAX_VALUE ? 0 : (int)next;
  }

  public void setHandler(LoadMoreHandler loadHandler, DwPanel dataPanel)
  {
    this.handler = loadHandler;
    this.panel = dataPanel;
  }

  public boolean hasHandler()
  {
    return handler != null;
  }

  /**
   * Shows or hides the bar.
   *
   * @param limitReached  true if the row limit was reached
   * @param limit         the limit that was used for the current result
   */
  public void update(boolean limitReached, int limit)
  {
    this.currentLimit = limit;
    boolean show = limitReached && handler != null && limit > 0;
    if (show)
    {
      NumberFormat nf = NumberFormat.getIntegerInstance();
      message.setText(ResourceMgr.getFormattedString("LblRowLimitReached", nf.format(limit)));
      loadMore.setText(ResourceMgr.getFormattedString("LblRowLimitLoadMore", nf.format(nextLimit(limit) - limit)));
      loadAll.setText(ResourceMgr.getString("LblRowLimitLoadAll"));
      loadMore.setToolTipText(ResourceMgr.getString("d_LblRowLimitLoadMore"));
      loadAll.setToolTipText(ResourceMgr.getString("d_LblRowLimitLoadAll"));
    }
    if (show != isVisible())
    {
      setVisible(show);
      revalidate();
    }
  }

  private void reload(int newLimit)
  {
    if (handler == null || panel == null) return;
    setVisible(false);
    revalidate();
    handler.reloadWithMaxRows(panel, newLimit);
  }
}
