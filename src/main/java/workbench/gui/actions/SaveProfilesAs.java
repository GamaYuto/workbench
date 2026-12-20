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

import java.awt.event.ActionEvent;
import java.util.List;

import javax.swing.JFileChooser;
import javax.swing.filechooser.FileFilter;

import workbench.WbManager;
import workbench.log.CallerInfo;
import workbench.log.LogMgr;
import workbench.resource.ResourceMgr;

import workbench.db.ConnectionMgr;
import workbench.db.ConnectionProfile;
import workbench.db.ProfileStorage;

import workbench.gui.WbSwingUtilities;
import workbench.gui.components.ExtensionFileFilter;
import workbench.gui.components.WbFileChooser;
import workbench.gui.profiles.GroupNode;

import workbench.util.ExceptionUtil;
import workbench.util.StringUtil;
import workbench.util.WbFile;

public class SaveProfilesAs
  extends WbAction
{
  private GroupNode toSave;

  public SaveProfilesAs()
  {
    this("MnuTxtFilesSaveProfilesAs");
  }

  public SaveProfilesAs(String textKey)
  {
    super();
    this.initMenuDefinition(textKey);
  }

  public void setGroupToSave(GroupNode toSave)
  {
    this.toSave = toSave;
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    try
    {
      WbFile defaultProfiles = ConnectionMgr.getInstance().getProfilesFile();
      WbFileChooser fc = new WbFileChooser(defaultProfiles.getParentFile());
      FileFilter xmlFilter = ExtensionFileFilter.getXmlFileFilter();
      fc.removeChoosableFileFilter(fc.getAcceptAllFileFilter());
      fc.addChoosableFileFilter(xmlFilter);
      fc.addChoosableFileFilter(ExtensionFileFilter.getPropertiesFileFilter());
      fc.setFileFilter(xmlFilter);
      fc.setFileSelectionMode(JFileChooser.FILES_ONLY);

      int choice = fc.showSaveDialog(WbManager.getInstance().getCurrentWindow());
      if (choice != JFileChooser.APPROVE_OPTION)
      {
        return;
      }

      WbFile newFile = new WbFile(fc.getSelectedFile());
      FileFilter currentFilter = fc.getFileFilter();
      if (currentFilter instanceof ExtensionFileFilter eff)
      {
        if (!StringUtil.equalStringIgnoreCase(newFile.getExtension(), eff.getDefaultExtension()))
        {
          newFile = new WbFile(newFile.getAbsolutePath() + "." + eff.getDefaultExtension());
        }
      }
      ProfileStorage writer = ProfileStorage.Factory.getStorageHandler(newFile);
      writer.saveProfiles(getProfilesToSave(), newFile);

      WbSwingUtilities.showMessage(WbManager.getInstance().getCurrentWindow(), ResourceMgr.getFormattedString("MsgProfilesSavedTo", newFile.getAbsolutePath()));
    }
    catch (Exception ex)
    {
      LogMgr.logError(new CallerInfo(){}, "Error saving profiles", ex);
      WbSwingUtilities.showMessage(WbManager.getInstance().getCurrentWindow(), ResourceMgr.getString("ErrSavingProfiles") + "\n" + ExceptionUtil.getDisplay(ex));
    }
  }

  private List<ConnectionProfile> getProfilesToSave()
  {
    if (toSave != null)
    {
      return toSave.getProfileNodes().stream().map(n -> n.getProfile()).toList();
    }
    return ConnectionMgr.getInstance().getProfiles();
  }
}
