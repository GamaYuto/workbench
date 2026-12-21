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
package workbench.gui.dialogs.export;

import java.io.File;
import java.util.Locale;

import workbench.db.exporter.DataExporter;
import workbench.db.exporter.ExportType;

import workbench.storage.DataStore;

import workbench.util.WbFile;

/**
 * Exports the content of a DataStore into an Excel (XLSX) file without asking for any options.
 *
 * The first row contains the column names, an auto filter is added to the header, the header row is fixed
 * and the width of the columns is adjusted to the content.
 * Numbers and dates are written as numbers and dates (not as text).
 *
 * @see ExportToExcelAction
 */
public class ExcelQuickExport
{
  /** The maximum number of rows of an Excel sheet (including the header row) */
  public static final int EXCEL_MAX_ROWS = 1048576;

  private static final int MAX_SHEET_NAME_LENGTH = 31;

  private ExcelQuickExport()
  {
  }

  /**
   * Check if all rows (and the header row) fit on a single sheet.
   */
  public static boolean fitsOnSheet(int dataRows)
  {
    return dataRows < EXCEL_MAX_ROWS;
  }

  /**
   * Write all rows of the DataStore into the file.
   *
   * @param ds      the data to export
   * @param output  the target file, an existing file is overwritten
   * @return the number of rows that were written
   * @throws IllegalArgumentException if the data does not fit into a sheet
   * @throws Exception if the file could not be written
   */
  public static long export(DataStore ds, WbFile output)
    throws Exception
  {
    if (!fitsOnSheet(ds.getRowCount()))
    {
      throw new IllegalArgumentException("Too many rows for an Excel sheet: " + ds.getRowCount());
    }

    DataExporter exporter = new DataExporter(ds.getOriginalConnection());
    exporter.setOutputType(ExportType.XLSX);
    exporter.setExportHeaders(true);
    exporter.setPageTitle(createSheetName(output));
    exporter.setEnableAutoFilter(true);
    exporter.setEnableFixedHeader(true);
    exporter.setOptimizeSpreadsheetColumns(true);
    exporter.setAppendInfoSheet(false);
    long rows = exporter.startExport(output, ds, null);
    if (!exporter.isSuccess())
    {
      CharSequence errors = exporter.getErrors();
      throw new java.io.IOException(errors == null ? "Export failed" : errors.toString());
    }
    return rows;
  }

  /**
   * The name of the sheet is the name of the file (without extension).
   * Excel does not allow some characters and limits the length of the name to 31 characters.
   */
  public static String createSheetName(File output)
  {
    String name = new WbFile(output).getFileName();
    if (name == null) name = "";
    name = name.replaceAll("[\\[\\]:*?/\\\\]", "_").trim();
    // Excel does not accept a name that starts or ends with an apostrophe
    while (name.startsWith("'")) name = name.substring(1);
    while (name.endsWith("'")) name = name.substring(0, name.length() - 1);
    if (name.length() > MAX_SHEET_NAME_LENGTH)
    {
      name = name.substring(0, MAX_SHEET_NAME_LENGTH).trim();
    }
    return name.isEmpty() ? "Data" : name;
  }

  /**
   * Make sure the file has the extension .xlsx (or .xlsm which is accepted as well).
   */
  public static WbFile ensureExtension(File file)
  {
    String name = file.getName().toLowerCase(Locale.ROOT);
    if (name.endsWith(".xlsx") || name.endsWith(".xlsm"))
    {
      return new WbFile(file);
    }
    return new WbFile(file.getParentFile(), file.getName() + ".xlsx");
  }
}
