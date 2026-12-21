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
package workbench.gui.actions;

import java.awt.event.ActionEvent;
import java.io.File;

import javax.swing.JFileChooser;
import javax.swing.SwingUtilities;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;
import workbench.resource.ResourceMgr;
import workbench.resource.Settings;

import workbench.db.exporter.PoiHelper;

import workbench.gui.WbSwingUtilities;
import workbench.gui.components.ExtensionFileFilter;
import workbench.gui.components.WbFileChooser;
import workbench.gui.components.WbTable;
import workbench.gui.dialogs.export.ExcelQuickExport;
import workbench.gui.dialogs.export.ExportFileDialog;

import workbench.storage.DataStore;

import workbench.util.ExceptionUtil;
import workbench.util.StringUtil;
import workbench.util.WbFile;
import workbench.util.WbThread;

/**
 * Save the result as an Excel file (.xlsx) with a single click: only the name of the file has to be selected.
 *
 * All options of the other file formats are available in "Save data as".
 *
 * @see ExcelQuickExport
 * @see SaveDataAsAction
 */
public class ExportToExcelAction
  extends WbAction
{
  private static final String DIALOG_ID = "workbench.export.excel.dialog";

  private final WbTable client;

  public ExportToExcelAction(WbTable table)
  {
    super();
    this.client = table;
    this.initMenuDefinition("MnuTxtExportExcel");
    this.setIcon("excel");
    this.setMenuItemName(ResourceMgr.MNU_TXT_DATA);
    this.setEnabled(false);
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    final DataStore ds = client.getDataStore();
    if (ds == null || ds.getRowCount() == 0) return;

    if (!PoiHelper.isXLSXAvailable())
    {
      WbSwingUtilities.showErrorMessage(client, ResourceMgr.getString("ErrNoXLSX"));
      return;
    }

    if (!ExcelQuickExport.fitsOnSheet(ds.getRowCount()))
    {
      String msg = ResourceMgr.getFormattedString("MsgExcelTooManyRows", ExcelQuickExport.EXCEL_MAX_ROWS - 1, ds.getRowCount());
      WbSwingUtilities.showErrorMessage(client, msg);
      return;
    }

    // invokeLater: the popup menu must be closed before the file dialog is displayed
    SwingUtilities.invokeLater(() -> selectFileAndExport(ds));
  }

  private void selectFileAndExport(DataStore ds)
  {
    WbFile target = selectFile(ds);
    if (target == null) return;

    final WbFile output = target;
    final int rowCount = ds.getRowCount();
    WbSwingUtilities.showWaitCursor(client);
    WbThread.startVirtualThread("ExcelExport", () ->
    {
      try
      {
        long rows = ExcelQuickExport.export(ds, output);
        SwingUtilities.invokeLater(() -> exportFinished(output, rows));
      }
      catch (Throwable th)
      {
        LogMgr.logError(new CallerInfo(){}, "Could not export " + rowCount + " rows to " + output, th);
        SwingUtilities.invokeLater(() ->
        {
          WbSwingUtilities.showDefaultCursor(client);
          WbSwingUtilities.showErrorMessage(client, ExceptionUtil.getDisplay(th));
        });
      }
    });
  }

  private void exportFinished(WbFile output, long rows)
  {
    WbSwingUtilities.showDefaultCursor(client);
    String msg = ResourceMgr.getFormattedString("MsgExcelExported", rows, output.getFullPath());
    if (WbSwingUtilities.getYesNo(client, msg))
    {
      ExportFileDialog.openFile(output);
    }
  }

  /**
   * Ask the user for the name of the file.
   *
   * @return the file or null if the dialog was cancelled
   */
  private WbFile selectFile(DataStore ds)
  {
    String lastDir = Settings.getInstance().getProperty(DIALOG_ID + ".lastdir", Settings.getInstance().getLastExportDir());
    File dir = StringUtil.isBlank(lastDir) ? null : new File(lastDir);

    WbFileChooser chooser = (dir != null && dir.isDirectory()) ? new WbFileChooser(dir) : new WbFileChooser();
    chooser.setSettingsID(DIALOG_ID);
    chooser.setDialogType(JFileChooser.SAVE_DIALOG);
    chooser.setDialogTitle(ResourceMgr.getString("MnuTxtExportExcel"));
    chooser.setAcceptAllFileFilterUsed(false);
    chooser.addChoosableFileFilter(ExtensionFileFilter.getXlsXFileFilter());
    chooser.setSelectedFile(new File(chooser.getCurrentDirectory(), ResourceMgr.getString("TxtExcelDefaultFile") + ".xlsx"));

    while (true)
    {
      int answer = chooser.showSaveDialog(WbSwingUtilities.getWindowAncestor(client));
      if (answer != JFileChooser.APPROVE_OPTION) return null;

      WbFile file = ExcelQuickExport.ensureExtension(chooser.getSelectedFile());
      if (file.exists())
      {
        String msg = ResourceMgr.getFormattedString("ErrDownloadFileExists", file.getFullPath());
        if (!WbSwingUtilities.getYesNo(client, msg)) continue;
      }

      File parent = file.getParentFile();
      if (parent != null)
      {
        Settings.getInstance().setProperty(DIALOG_ID + ".lastdir", parent.getAbsolutePath());
        Settings.getInstance().setLastExportDir(parent.getAbsolutePath());
      }
      return file;
    }
  }
}
