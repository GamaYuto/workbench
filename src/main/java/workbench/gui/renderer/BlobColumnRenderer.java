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

import java.awt.Dimension;
import java.io.File;
import java.util.EventObject;
import java.util.Objects;

import javax.swing.JPanel;

import workbench.WbManager;
import workbench.resource.GuiSettings;
import workbench.resource.ResourceMgr;

import workbench.gui.components.*;

import workbench.util.MimeTypeHeader;

/**
 * A class to render and edit BLOB columns in a result set.
 * <br/>
 * It uses a BlobColumnPanel to display the information to the user. The renderer
 * is registered with the BlobColumnPanel's button as an actionlistener and will then
 * display a dialog with details about the blob.
 * <br/>
 *
 * @see workbench.gui.components.BlobHandler#showBlobInfoDialog(java.awt.Frame, Object, boolean)
 * @see workbench.gui.dialogs.ImagePanel
 */
public class BlobColumnRenderer
  extends AbstractDialogRenderer
  implements WbRenderer
{
  private ButtonDisplayPanel buttonPanel;
  private boolean showImagePreview;
  private Dimension imagePreviewSize;

  public BlobColumnRenderer()
  {
    super();
  }

  public Dimension getButtonSize()
  {
    return buttonPanel.getButtonSize();
  }

  @Override
  public boolean isCellEditable(EventObject e)
  {
    return false;
  }

  public void enableImagePreview(Dimension d)
  {
    if (Objects.equals(d, this.imagePreviewSize)) return;

    if (this.buttonPanel != null)
    {
      this.buttonPanel.clear();
    }

    this.showImagePreview = true;
    this.imagePreviewSize = d;
    if (this.buttonPanel != null)
    {
      this.buttonPanel.setImagePreviewSize(imagePreviewSize);
    }
  }

  @Override
  public String getDisplayValue()
  {
    return buttonPanel.getDisplayValue();
  }

  @Override
  public int getHorizontalAlignment()
  {
    return buttonPanel.getHorizontalAlignment();
  }

  @Override
  public void prepareDisplay(Object value)
  {
  }

  @Override
  public Dimension getDisplaySize()
  {
    return buttonPanel.getDisplaySize();
  }

  @Override
  protected JPanel createDisplayPanel()
  {
    buttonPanel = new ButtonDisplayPanel();
    buttonPanel.setTable(currentTable);
    buttonPanel.setToolTipText(ResourceMgr.getDescription("LblShowBlobInfo", true));
    if (this.showImagePreview)
    {
      this.buttonPanel.setImagePreviewSize(imagePreviewSize == null ? GuiSettings.getImagePreviewSize() : imagePreviewSize);
    }
    return buttonPanel;
  }

  @Override
  protected void setCurrentValue(Object value)
  {
    if (value == null)
    {
      buttonPanel.setDisplayValue("");
    }
    else if (showImagePreview && MimeTypeHeader.isImage(value))
    {
      buttonPanel.setDisplayImage(value);
    }
    else
    {
      buttonPanel.setDisplayValue("(BLOB)");
    }
  }

  @Override
  protected void showEditDialog(boolean allowEditing, boolean ctrlPressed, boolean shiftPressed)
  {
    showEditDialog(allowEditing, ctrlPressed, shiftPressed, currentTable, currentValue, currentRow, currentColumn);
  }

  public static void showEditDialog(boolean allowEditing, boolean ctrlPressed, boolean shiftPressed, WbTable table, Object toShow, int row, int column)
  {
    BlobHandler handler = new BlobHandler();

    if (ctrlPressed)
    {
      handler.showBlobAsText(toShow);
    }
    else if (shiftPressed)
    {
      handler.showBlobAsImage(toShow);
    }
    else
    {
      handler.showBlobInfoDialog(WbManager.getInstance().getCurrentWindow(), toShow, !allowEditing);
    }

    if (allowEditing)
    {
      File f = handler.getUploadFile();
      if (f != null)
      {
        table.setValueAt(f, row, column);
      }
      else if (handler.isChanged())
      {
        table.setValueAt(handler.getNewValue(), row, column);
      }
      else if (handler.setToNull())
      {
        table.setValueAt(null, row, column);
      }
    }
  }
}
