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
package workbench.gui.dialogs;

import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.image.ImageObserver;
import java.util.Map;
import java.util.Objects;

import javax.swing.JPanel;
import javax.swing.UIManager;

import workbench.resource.ResourceMgr;

import workbench.util.ImageScaler;
import workbench.util.ImageUtil;

/**
 * A panel that displays a BLOB or byte[] as a scaled image.
 *
 */
public class ImagePanel
  extends JPanel
{
  private Image displayImage;
  private ImageObserver observer;
  private Dimension previewSize;

  public void setImage(Object image)
  {
    clear();
    displayImage = ImageUtil.createImage(image);
  }

  public void setPreviewSize(Dimension minImageSize)
  {
    if (Objects.equals(minImageSize, this.previewSize)) return;
    this.previewSize = minImageSize;
  }

  public void setObserver(ImageObserver observer)
  {
    this.observer = observer;
  }

  public void clear()
  {
    if (displayImage != null)
    {
      displayImage.flush();
    }
    displayImage = null;
  }

  public Dimension getCurrentPreviewSize()
  {
    return this.previewSize;
  }

  public Dimension getPreviewSizeToUse()
  {
    Dimension thisSize = getSize();
    return isBiggerThanPreview(thisSize) ? thisSize : previewSize;
  }

  private boolean isBiggerThanPreview(Dimension size)
  {
    if (previewSize == null) return true;
    if (size == null) return false;
    return (size.width > previewSize.width && size.height > previewSize.height);
  }

  @Override
  public Dimension getPreferredSize()
  {
    return getPreviewSizeToUse();
  }

  @Override
  public void paintComponent(Graphics g)
  {
    super.paintComponent(g);

    int panelWidth = getWidth();
    int panelHeight = getHeight();
    Graphics2D g2 = (Graphics2D)g;
    g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

    if (displayImage != null)
    {
      int imgWidth = displayImage.getWidth(observer);
      int imgHeight = displayImage.getHeight(observer);
      Dimension original = new Dimension(imgWidth, imgHeight);
      double scaleFactor = ImageScaler.getScaleFactorToFit(original, getPreviewSizeToUse());

      int scaledWidth = (int)(imgWidth * scaleFactor);
      int scaledHeight = (int)(imgHeight * scaleFactor);

      g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
      g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

      int x = 0;
      int y = 0;

      if (scaledWidth < panelWidth)
      {
        x = (panelWidth - scaledWidth) / 2;
      }
      if (scaledHeight < panelHeight)
      {
        y = (panelHeight - scaledHeight) / 2;
      }
      g2.drawImage(displayImage, x, y, scaledWidth, scaledHeight, null);
    }
    else
    {
      String txt = ResourceMgr.getString("ErrImgNotSupp");
      Font std = UIManager.getDefaults().getFont("Label.font");
      Font f = std.deriveFont((float)12);
      g.setFont(f);
      FontMetrics fm = g.getFontMetrics();
      int width = fm.stringWidth(txt);
      int height = fm.getHeight();
      int x = (panelWidth - width) / 2;
      int y = (panelHeight - height) / 2;

      Toolkit tk = Toolkit.getDefaultToolkit();
      Map renderingHints = (Map)tk.getDesktopProperty("awt.font.desktophints");
      g2.addRenderingHints(renderingHints);

      g2.drawString(txt, x, y);
    }
  }

}
