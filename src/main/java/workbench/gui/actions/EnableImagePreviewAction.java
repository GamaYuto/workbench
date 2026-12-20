/*
 * This file is part of SQL Workbench/J, https://www.sql-workbench.eu
 *
 * Copyright 2002-2026 Thomas Kellerer.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * You may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */
package workbench.gui.actions;

import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.ActionEvent;

import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import workbench.interfaces.ValidatingComponent;
import workbench.resource.GuiSettings;
import workbench.resource.ResourceMgr;
import workbench.resource.Settings;

import workbench.gui.WbSwingUtilities;
import workbench.gui.components.ValidatingDialog;
import workbench.gui.components.WbTable;
import workbench.gui.components.WbTraversalPolicy;

public class EnableImagePreviewAction
  extends WbAction
{
  private final WbTable table;
  private final int popupColumnIndex;

  public EnableImagePreviewAction(WbTable table, int popupColumnIndex)
  {
    super();
    this.table = table;
    this.popupColumnIndex = popupColumnIndex;
    this.setMenuTextByKey("MnuTxtEnableImgPreview");
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    Dimension size = getPreviewSize(isShiftPressed(e));
    if (size == null) return;

    String column = table.getColumnName(popupColumnIndex);
    table.enableImagePreview(column, size);
    table.updateImagePreview();

    WbSwingUtilities.invokeLater(() ->
    {
      table.optimizeColumnWidth(popupColumnIndex);
      table.optimizeRowHeight();
    });
  }

  @Override
  public boolean useInToolbar()
  {
    return false;
  }

  private Dimension getPreviewSize(boolean useDefault)
  {
    Dimension result = GuiSettings.getImagePreviewSize();
    if (useDefault && result != null)
    {
      return result;
    }

    InputPanel input = new InputPanel(result);

    Window window = WbSwingUtilities.getWindowAncestor(table);
    String title = ResourceMgr.getString("LblPreviewSize");
    boolean ok = ValidatingDialog.showConfirmDialog(window, input, title);
    if (ok)
    {
      if (input.useAsDefault.isSelected())
      {
        GuiSettings.setImagePreviewSize(input.getPreviewSize());
      }
      return input.getPreviewSize();
    }
    return null;
  }

  private static class InputPanel
    extends JPanel
    implements ValidatingComponent
  {
    private final JLabel sizeLabel = new JLabel(ResourceMgr.getString("LblPreviewSize"));
    private final JTextField sizeInput = new JTextField();
    private final JCheckBox useAsDefault = new JCheckBox(ResourceMgr.getString("LblPreviewSizeAsDefault"));

    public InputPanel(Dimension defaultValue)
    {
      super(new GridBagLayout());
      WbTraversalPolicy policy = new WbTraversalPolicy();
      policy.setDefaultComponent(sizeInput);
      policy.addComponent(sizeInput);
      policy.addComponent(useAsDefault);
      setFocusTraversalPolicy(policy);

      useAsDefault.setBorder(null);
      useAsDefault.setHorizontalTextPosition(SwingConstants.LEFT);

      sizeInput.setToolTipText(ResourceMgr.getDescription("LblPreviewSize"));

      if (defaultValue != null)
      {
        sizeInput.setText(Settings.dimensionToString(defaultValue));
      }
      WbSwingUtilities.setMinTextSize(sizeInput, 10);
      GridBagConstraints gc = new GridBagConstraints();
      gc.gridx = 0;
      gc.gridy = 0;
      gc.insets = new Insets(0,0,0,0);
      gc.anchor = GridBagConstraints.BASELINE_LEADING;
      gc.fill = GridBagConstraints.NONE;
      gc.weightx = 0;
      gc.weighty = 0;
      add(sizeLabel, gc);

      gc.gridx ++;
      gc.insets = new Insets(0,10,0,5);
      gc.fill = GridBagConstraints.HORIZONTAL;
      gc.weighty = 0.0;
      gc.weightx = 0.0;
      add(sizeInput, gc);

      gc.gridx = 0;
      gc.gridy = 1;
      gc.gridwidth = 2;
      gc.weighty = 1.0;
      gc.weightx = 1.0;
      gc.insets = new Insets(10,0,0,0);
      add(useAsDefault, gc);
    }

    public Dimension getPreviewSize()
    {
      return Settings.parseDimensionString(sizeInput.getText());
    }

    @Override
    public boolean validateInput()
    {
      return getPreviewSize() != null;
    }

    @Override
    public void componentDisplayed()
    {
      sizeInput.requestFocus();
    }

    @Override
    public void componentWillBeClosed()
    {
    }
  }

}
