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
package workbench.gui.settings;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.ComboBoxModel;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import workbench.interfaces.Restoreable;
import workbench.resource.RelativePathType;
import workbench.resource.ResourceMgr;
import workbench.resource.Settings;

import workbench.gui.components.WbFilePicker;

import workbench.util.StringUtil;

public class WorkspaceOptions
  extends JPanel
  implements Restoreable, ActionListener
{
  public WorkspaceOptions()
  {
    super();
    initComponents();
    baseDir.setSelectDirectoryOnly(true);
    baseDir.setLastDirProperty("workbench.workspace.lastbasedir");
    customRelDir.setSelectDirectoryOnly(true);
    customRelDir.setLastDirProperty("workbench.workspace.lastreldir");

    EnumEntry<ExternalFileHandling>[] types = new EnumEntry[] {
      new EnumEntry(ExternalFileHandling.link, "LblFileWksplink"),
      new EnumEntry(ExternalFileHandling.content, "LblFileWkspcontent"),
      new EnumEntry(ExternalFileHandling.none, "LblFileWkspnone")
    };
    fileHandling.setModel(new DefaultComboBoxModel<>(types));

    EnumEntry<RelativePathType>[] relTypes = new EnumEntry[] {
      new EnumEntry(RelativePathType.none, "LblRelPathNone"),
      new EnumEntry(RelativePathType.configDir, "LblRelPathConfigDir"),
      new EnumEntry(RelativePathType.workspaceBaseDir, "LblRelPathWorkspaceBaseDir"),
      new EnumEntry(RelativePathType.workspaceFile, "LblRelPathWorkspace"),
      new EnumEntry(RelativePathType.profileScriptDir, "LblRelPathProfileScriptDir"),
      new EnumEntry(RelativePathType.custom, "LblRelPathCustomDir")
    };
    relFilePathType.setModel(new DefaultComboBoxModel<>(relTypes));
  }

  @Override
  public void restoreSettings()
  {
    autoSaveWorkspace.setSelected(Settings.getInstance().getAutoSaveWorkspace());
    int minutes = Settings.getInstance().getAutoSaveWorkspaceInterval();
    if (minutes > 0)
    {
      autoSaveInterval.setText(Integer.toString(minutes));
    }
    else
    {
      autoSaveInterval.setText("");
    }
    baseDir.setSelectedFile(Settings.getInstance().getWorkspaceDir());
    setSelectedItem(fileHandling, Settings.getInstance().getFilesInWorkspaceHandling());
    setSelectedItem(relFilePathType, Settings.getInstance().getWorkspaceRelativePathType());
    customRelDir.setSelectedFile(Settings.getInstance().getCustomWorkspaceBaseFileDir(null));
    checkRelFileType();
  }

  private <E extends Enum> void setSelectedItem(JComboBox<EnumEntry<E>> combo, E toSet)
  {
    if (toSet == null) return;
    ComboBoxModel<EnumEntry<E>> model = combo.getModel();
    int index = -1;
    for (int i=0; i < model.getSize(); i++)
    {
      if (model.getElementAt(i).getEntry() == toSet)
      {
        index = i;
        break;
      }
    }
    if (index > -1)
    {
      combo.setSelectedIndex(index);
    }
    else
    {
      combo.setSelectedIndex(0);
    }
  }

  private <E extends Enum> E getSelectedItem(JComboBox<EnumEntry<E>> combo, E defaultValue)
  {
    int index = combo.getSelectedIndex();
    if (index > -1)
    {
      return combo.getModel().getElementAt(index).getEntry();
    }
    return defaultValue;
  }

  @Override
  public void saveSettings()
  {
    Settings set = Settings.getInstance();
    set.setAutoSaveWorkspace(autoSaveWorkspace.isSelected());
    String minutes = StringUtil.trimToNull(autoSaveInterval.getText());
    set.setAutoSaveWorkspaceInterval(StringUtil.getIntValue(minutes, 0));

    set.setFilesInWorkspaceHandling(getSelectedItem(fileHandling, ExternalFileHandling.link));

    set.setWorkspaceDir(StringUtil.trimToNull(baseDir.getFilename()));
    set.setWorkspaceRelativePathType(getSelectedItem(relFilePathType, RelativePathType.none));
    set.setCustomWorkspaceBaseFileDir(customRelDir.getFilename());
  }

  private void checkRelFileType()
  {
    customRelDir.setEnabled(RelativePathType.custom == getSelectedItem(relFilePathType, RelativePathType.none));
  }

  /** This method is called from within the constructor to
   * initialize the form.
   * WARNING: Do NOT modify this code. The content of this method is
   * always regenerated by the Form Editor.
   */
  // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
  private void initComponents()
  {
    GridBagConstraints gridBagConstraints;

    autoSaveWorkspace = new JCheckBox();
    jLabel3 = new JLabel();
    fileHandling = new JComboBox<>();
    jLabel1 = new JLabel();
    autoSaveInterval = new JTextField();
    jLabel2 = new JLabel();
    jLabel4 = new JLabel();
    relFilePathType = new JComboBox<>();
    customRelDir = new WbFilePicker();
    baseDir = new WbFilePicker();

    setLayout(new GridBagLayout());

    autoSaveWorkspace.setText(ResourceMgr.getString("LblAutoSaveWksp")); // NOI18N
    autoSaveWorkspace.setToolTipText(ResourceMgr.getString("d_LblAutoSaveWksp")); // NOI18N
    autoSaveWorkspace.setBorder(null);
    autoSaveWorkspace.setHorizontalAlignment(SwingConstants.LEFT);
    autoSaveWorkspace.setHorizontalTextPosition(SwingConstants.RIGHT);
    autoSaveWorkspace.setIconTextGap(5);
    gridBagConstraints = new GridBagConstraints();
    gridBagConstraints.gridx = 0;
    gridBagConstraints.gridy = 0;
    gridBagConstraints.gridwidth = 2;
    gridBagConstraints.anchor = GridBagConstraints.WEST;
    gridBagConstraints.insets = new Insets(0, 3, 3, 0);
    add(autoSaveWorkspace, gridBagConstraints);

    jLabel3.setText(ResourceMgr.getString("LblRememberFileWksp")); // NOI18N
    gridBagConstraints = new GridBagConstraints();
    gridBagConstraints.gridx = 0;
    gridBagConstraints.gridy = 3;
    gridBagConstraints.anchor = GridBagConstraints.WEST;
    gridBagConstraints.insets = new Insets(4, 3, 0, 0);
    add(jLabel3, gridBagConstraints);
    gridBagConstraints = new GridBagConstraints();
    gridBagConstraints.gridx = 1;
    gridBagConstraints.gridy = 3;
    gridBagConstraints.anchor = GridBagConstraints.WEST;
    gridBagConstraints.insets = new Insets(1, 8, 0, 0);
    add(fileHandling, gridBagConstraints);

    jLabel1.setText(ResourceMgr.getString("LblAutoSaveWkspInt")); // NOI18N
    gridBagConstraints = new GridBagConstraints();
    gridBagConstraints.gridx = 0;
    gridBagConstraints.gridy = 1;
    gridBagConstraints.anchor = GridBagConstraints.WEST;
    gridBagConstraints.insets = new Insets(0, 3, 0, 0);
    add(jLabel1, gridBagConstraints);
    gridBagConstraints = new GridBagConstraints();
    gridBagConstraints.gridx = 1;
    gridBagConstraints.gridy = 1;
    gridBagConstraints.fill = GridBagConstraints.HORIZONTAL;
    gridBagConstraints.anchor = GridBagConstraints.WEST;
    gridBagConstraints.weightx = 1.0;
    gridBagConstraints.insets = new Insets(0, 8, 5, 15);
    add(autoSaveInterval, gridBagConstraints);

    jLabel2.setText(ResourceMgr.getString("LblWkspBaseDir")); // NOI18N
    jLabel2.setToolTipText(ResourceMgr.getString("d_LblWkspBaseDir")); // NOI18N
    gridBagConstraints = new GridBagConstraints();
    gridBagConstraints.gridx = 0;
    gridBagConstraints.gridy = 2;
    gridBagConstraints.anchor = GridBagConstraints.WEST;
    gridBagConstraints.insets = new Insets(0, 3, 0, 0);
    add(jLabel2, gridBagConstraints);

    jLabel4.setText(ResourceMgr.getString("LblRelPathType")); // NOI18N
    gridBagConstraints = new GridBagConstraints();
    gridBagConstraints.gridx = 0;
    gridBagConstraints.gridy = 4;
    gridBagConstraints.anchor = GridBagConstraints.WEST;
    gridBagConstraints.insets = new Insets(5, 3, 0, 0);
    add(jLabel4, gridBagConstraints);

    relFilePathType.addActionListener(this);
    gridBagConstraints = new GridBagConstraints();
    gridBagConstraints.gridx = 1;
    gridBagConstraints.gridy = 4;
    gridBagConstraints.anchor = GridBagConstraints.WEST;
    gridBagConstraints.insets = new Insets(4, 8, 0, 0);
    add(relFilePathType, gridBagConstraints);
    gridBagConstraints = new GridBagConstraints();
    gridBagConstraints.gridx = 1;
    gridBagConstraints.gridy = 5;
    gridBagConstraints.fill = GridBagConstraints.HORIZONTAL;
    gridBagConstraints.anchor = GridBagConstraints.NORTHWEST;
    gridBagConstraints.weightx = 1.0;
    gridBagConstraints.weighty = 1.0;
    gridBagConstraints.insets = new Insets(7, 9, 0, 15);
    add(customRelDir, gridBagConstraints);
    gridBagConstraints = new GridBagConstraints();
    gridBagConstraints.gridx = 1;
    gridBagConstraints.gridy = 2;
    gridBagConstraints.fill = GridBagConstraints.HORIZONTAL;
    gridBagConstraints.anchor = GridBagConstraints.WEST;
    gridBagConstraints.insets = new Insets(0, 8, 9, 15);
    add(baseDir, gridBagConstraints);
  }

  // Code for dispatching events from components to event handlers.

  public void actionPerformed(ActionEvent evt)
  {
    if (evt.getSource() == relFilePathType)
    {
      WorkspaceOptions.this.relFilePathTypeActionPerformed(evt);
    }
  }// </editor-fold>//GEN-END:initComponents

  private void relFilePathTypeActionPerformed(ActionEvent evt)//GEN-FIRST:event_relFilePathTypeActionPerformed
  {//GEN-HEADEREND:event_relFilePathTypeActionPerformed
    checkRelFileType();
  }//GEN-LAST:event_relFilePathTypeActionPerformed

  // Variables declaration - do not modify//GEN-BEGIN:variables
  private JTextField autoSaveInterval;
  private JCheckBox autoSaveWorkspace;
  private WbFilePicker baseDir;
  private WbFilePicker customRelDir;
  private JComboBox<EnumEntry<ExternalFileHandling>> fileHandling;
  private JLabel jLabel1;
  private JLabel jLabel2;
  private JLabel jLabel3;
  private JLabel jLabel4;
  private JComboBox<EnumEntry<RelativePathType>> relFilePathType;
  // End of variables declaration//GEN-END:variables

}
