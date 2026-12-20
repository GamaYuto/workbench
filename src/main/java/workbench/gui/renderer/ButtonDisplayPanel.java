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
package workbench.gui.renderer;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.awt.geom.Rectangle2D;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import workbench.resource.IconMgr;

import workbench.gui.components.WbTable;
import workbench.gui.dialogs.ImagePanel;

import workbench.util.StringUtil;

/**
 * A panel with a button to open the BlobInfo dialog.
 * <br/>
 * If blob data is available the panel will display (BLOB) if the data
 * is null, nothing will be displayed.
 *
 * Instead of displaying an info text, it's possible to show the blob contents
 * as an image preview.
 *
 * @see BlobColumnRenderer
 */
public class ButtonDisplayPanel
  extends JPanel
  implements WbRenderer
{
  private final int BUTTON_WIDTH = IconMgr.getInstance().getSizeForLabel()+1;
  private final JButton openButton = new JButton("...");
  private final JLabel label = new JLabel();
  private final ImagePanel image = new ImagePanel();
  private final GridBagConstraints displayConstraints;
  private boolean isImageShowing = false;

  public ButtonDisplayPanel()
  {
    super();
    setLayout(new GridBagLayout());
    openButton.setEnabled(true);
    openButton.setFocusable(false);
    openButton.setIconTextGap(0);

    Dimension d = new Dimension(BUTTON_WIDTH, BUTTON_WIDTH);
    openButton.setPreferredSize(d);
    openButton.setMaximumSize(d);
    openButton.setMinimumSize(d);
    label.setBorder(null);

    label.setHorizontalTextPosition(SwingConstants.LEADING);
    label.setVerticalTextPosition(SwingConstants.BOTTOM);
    GridBagConstraints c = new GridBagConstraints();
    c.gridx = 0;
    c.gridy = 0;
    c.weightx = 1;
    c.weighty = 1;
    c.fill = GridBagConstraints.BOTH;
    c.anchor = GridBagConstraints.LINE_START;
    displayConstraints = (GridBagConstraints)c.clone();
    c.insets = new Insets(1,0,0,0);
    add(label, c);

    c.insets = new Insets(0,0,0,0);
    c.gridx = 1;
    c.weightx = 0;
    c.weighty = 1;
    c.fill = GridBagConstraints.NONE;
    c.anchor = GridBagConstraints.LINE_END;
    add(openButton, c);
  }

  public void clear()
  {
    image.clear();
  }

  public Dimension getButtonSize()
  {
    return openButton.getPreferredSize();
  }

  public Dimension getImagePreviewSize()
  {
    return image.getCurrentPreviewSize();
  }

  public void setImagePreviewSize(Dimension size)
  {
    image.setPreviewSize(size);
  }

  @Override
  public Dimension getDisplaySize()
  {
    Dimension contentSize;
    Insets insets = getInsets();
    int buttonWidth = openButton.getPreferredSize().width;
    int addWidth = (int)(buttonWidth * 1.5) + insets.left + insets.right;
    if (isImageShowing)
    {
      contentSize = new Dimension(image.getCurrentPreviewSize());
    }
    else
    {
      FontMetrics fm = label.getFontMetrics(label.getFont());
      Rectangle2D size = fm.getStringBounds(label.getText(), getGraphics());
      contentSize = new Dimension(size.getBounds().width, size.getBounds().height);
    }
    int height = Math.max(contentSize.height, (int)openButton.getPreferredSize().height);
    contentSize.setSize(contentSize.width + addWidth, height + insets.bottom + insets.top);
    return contentSize;
  }

  public void setTable(WbTable table)
  {
    this.image.setObserver(table);
  }

  @Override
  public Insets getInsets()
  {
    return ToolTipRenderer.getDefaultInsets();
  }

  private void showLabel()
  {
    if (isImageShowing)
    {
      image.clear();
      remove(image);
      add(label, displayConstraints);
      isImageShowing = false;
    }
  }

  private void showImagePanel()
  {
    if (!isImageShowing)
    {
      this.label.setText("");
      remove(label);
      add(image, displayConstraints);
      isImageShowing = true;
    }
  }

  public void setDisplayImage(Object value)
  {
    showImagePanel();
    this.image.setImage(value);
    image.revalidate();
    revalidate();
  }

  public void setDisplayValue(Object value)
  {
    if (value instanceof String text)
    {
      showLabel();
      this.label.setText(StringUtil.coalesce(text, ""));
      this.label.setIcon(null);
    }
    else
    {
      showLabel();
      this.label.setText("");
      this.label.setIcon(null);
    }
    revalidate();
  }

  public void addActionListener(ActionListener l)
  {
    if (openButton != null) openButton.addActionListener(l);
  }

  public void removeActionListener(ActionListener l)
  {
    if (openButton != null) openButton.removeActionListener(l);
  }

  @Override
  public void setFont(Font f)
  {
    super.setFont(f);
    if (label != null) label.setFont(f);
  }

  @Override
  public void setBackground(Color c)
  {
    super.setBackground(c);
    if (label != null) label.setBackground(c);
    if (image != null) image.setBackground(c);
  }

  @Override
  public void setForeground(Color c)
  {
    super.setForeground(c);
    if (label != null) label.setForeground(c);
  }

  @Override
  public String getDisplayValue()
  {
    return label.getText();
  }

  @Override
  public int getHorizontalAlignment()
  {
    return SwingConstants.LEFT;
  }

  @Override
  public void prepareDisplay(Object value)
  {
  }

}
