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
package workbench.sql.macros;

import java.awt.Component;
import java.io.File;

import javax.swing.JFileChooser;
import javax.swing.filechooser.FileFilter;

import workbench.WbManager;
import workbench.resource.DirectorySaveStrategy;
import workbench.resource.ResourceMgr;
import workbench.resource.Settings;

import workbench.gui.WbSwingUtilities;
import workbench.gui.YesNoCancel;
import workbench.gui.components.ExtensionFileFilter;
import workbench.gui.components.WbFileChooser;

import workbench.util.WbFile;

public class MacroFileSelector
{
  public static final String LAST_DIR_PROPERTY = "workbench.macros.lastdir";

  public MacroFileSelector()
  {
  }

  public boolean canLoadMacros(int clientId)
  {
    if (!MacroManager.getInstance().getMacros(clientId).isModified()) return true;

    YesNoCancel result = WbSwingUtilities.getYesNoCancel(WbManager.getInstance().getCurrentWindow(), ResourceMgr.getString("MsgConfirmUnsavedMacros"));
    if (result == YesNoCancel.yes)
    {
      MacroManager.getInstance().save();
    }
    return result == YesNoCancel.yes;
  }

  public WbFile selectStorageForLoad(Component parent, int clientId)
  {
    if (!canLoadMacros(clientId)) return null;
    return selectStorageFile(parent, false, MacroManager.getInstance().getMacros(clientId).getCurrentFile());
  }

  public WbFile selectStorageForSave(Component parent, int clientId)
  {
    return selectStorageFile(parent, true, MacroManager.getInstance().getMacros(clientId).getCurrentFile());
  }
  
  private WbFile selectStorageFile(Component parent, boolean forSave, File currentFile)
  {
    String lastDir = Settings.getInstance().getProperty(LAST_DIR_PROPERTY, Settings.getInstance().getMacroBaseDirectory().getAbsolutePath());

    JFileChooser fc = new WbFileChooser(lastDir);
    fc.removeChoosableFileFilter(fc.getAcceptAllFileFilter());
    fc.setFileSelectionMode(JFileChooser.FILES_AND_DIRECTORIES);
    FileFilter xmlFilter = ExtensionFileFilter.getXmlFileFilter();
    FileFilter dirFilter = ExtensionFileFilter.getDirectoryFileFilter();
    fc.addChoosableFileFilter(xmlFilter);
    fc.addChoosableFileFilter(dirFilter);
    if (forSave && currentFile != null && currentFile.isDirectory())
    {
      fc.setFileFilter(dirFilter);
    }
    else
    {
      fc.setFileFilter(xmlFilter);
    }
    if (forSave && currentFile != null)
    {
      fc.setSelectedFile(currentFile);
    }

    fc.setMultiSelectionEnabled(false);
    fc.setDialogTitle(ResourceMgr.getString("MsgSelectMacroFile"));

    int answer = JFileChooser.CANCEL_OPTION;

    File selectedFile = null;
    boolean done = false;
    while (!done)
    {
      if (forSave)
      {
        answer = fc.showSaveDialog(parent);
      }
      else
      {
        answer = fc.showOpenDialog(parent);
      }

      if (answer == JFileChooser.CANCEL_OPTION)
      {
        break;
      }

      if (answer == JFileChooser.APPROVE_OPTION)
      {
        selectedFile = fc.getSelectedFile();

        if (!isValidSelection(selectedFile))
        {
          YesNoCancel choice = confirmDirectorySelection(parent, selectedFile);
          if (choice == YesNoCancel.cancel)
          {
            selectedFile = null;
            break;
          }

          if (choice == YesNoCancel.no)
          {
            done = false;
            continue;
          }
        }

        if (forSave)
        {
          selectedFile = checkFileExtension(selectedFile);
        }
        done = true;
        lastDir = fc.getCurrentDirectory().getAbsolutePath();
        Settings.getInstance().setProperty(LAST_DIR_PROPERTY, lastDir);
      }
    }

    if (selectedFile == null)
    {
      return null;
    }

    return new WbFile(selectedFile);
  }

  private File checkFileExtension(File selectedFile)
  {
    WbFile wb = new WbFile(selectedFile);
    String ext = wb.getExtension();
    if (!wb.isDirectory() && !ext.equalsIgnoreCase("xml"))
    {
      String fullname = wb.getFullPath() + ".xml";
      selectedFile = new File(fullname);
    }
    return selectedFile;
  }

  private YesNoCancel confirmDirectorySelection(Component parent, File selected)
  {
    String msg = ResourceMgr.getFormattedString("MsgMacroDirNotEmpty", selected.getAbsolutePath());
    return WbSwingUtilities.getYesNoCancel(parent, msg);
  }

  private boolean isValidSelection(File selected)
  {
    if (selected == null) return false;
    if (selected.isFile() || !selected.exists())
    {
      return true;
    }

    // Only allow directories that are empty or are already used for macros
    File props = new File(selected, DirectoryMacroPersistence.GROUP_INFO_FILE);
    if (props.exists())
    {
      return true;
    }

    DirectorySaveStrategy saveStrategy = Settings.getInstance().getDirectoryBaseMacroStorageSaveStrategy();
    if (saveStrategy == DirectorySaveStrategy.Merge)
    {
      return true;
    }

    File[] files = selected.listFiles();
    if (files != null)
    {
      for (File f : files)
      {
        if (f.isDirectory())
        {
          File mp = new File(f, DirectoryMacroPersistence.GROUP_INFO_FILE);
          if (mp.exists()) return true;
        }
      }
    }
    return (files == null || files.length == 0);
  }

}
