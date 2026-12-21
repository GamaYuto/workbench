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
import java.io.FileInputStream;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.sql.Types;

import workbench.TestUtil;
import workbench.WbTestCase;

import workbench.db.ColumnIdentifier;

import workbench.storage.DataStore;
import workbench.storage.ResultInfo;

import workbench.util.WbFile;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ExcelQuickExportTest
  extends WbTestCase
{
  public ExcelQuickExportTest()
  {
    super("ExcelQuickExportTest");
  }

  @Test
  public void testCreateSheetName()
  {
    assertEquals("ventas", ExcelQuickExport.createSheetName(new File("c:/temp/ventas.xlsx")));
    assertEquals("a_b_c_d_e_f", ExcelQuickExport.createSheetName(new File("a[b]c_d_e_f.xlsx")));
    assertEquals("Data", ExcelQuickExport.createSheetName(new File(".xlsx")));
    assertEquals("mi hoja", ExcelQuickExport.createSheetName(new File("'mi hoja'.xlsx")));
    String longName = "x".repeat(50);
    assertEquals(31, ExcelQuickExport.createSheetName(new File(longName + ".xlsx")).length());
  }

  @Test
  public void testEnsureExtension()
  {
    assertEquals("result.xlsx", ExcelQuickExport.ensureExtension(new File("result")).getName());
    assertEquals("result.xlsx", ExcelQuickExport.ensureExtension(new File("result.xlsx")).getName());
    assertEquals("result.XLSX", ExcelQuickExport.ensureExtension(new File("result.XLSX")).getName());
    assertEquals("result.xlsm", ExcelQuickExport.ensureExtension(new File("result.xlsm")).getName());
    assertEquals("result.csv.xlsx", ExcelQuickExport.ensureExtension(new File("result.csv")).getName());
  }

  @Test
  public void testFitsOnSheet()
  {
    assertTrue(ExcelQuickExport.fitsOnSheet(0));
    assertTrue(ExcelQuickExport.fitsOnSheet(1048575));
    assertFalse(ExcelQuickExport.fitsOnSheet(1048576));
    assertFalse(ExcelQuickExport.fitsOnSheet(2000000));
  }

  @Test
  public void testExport()
    throws Exception
  {
    ColumnIdentifier id = new ColumnIdentifier("id", Types.INTEGER);
    ColumnIdentifier name = new ColumnIdentifier("name", Types.VARCHAR);
    ColumnIdentifier price = new ColumnIdentifier("price", Types.DECIMAL);
    ColumnIdentifier created = new ColumnIdentifier("created", Types.TIMESTAMP);
    ColumnIdentifier active = new ColumnIdentifier("active", Types.BOOLEAN);
    ResultInfo info = new ResultInfo(new ColumnIdentifier[] { id, name, price, created, active });
    DataStore ds = new DataStore(info);

    int row = ds.addRow();
    ds.setValue(row, 0, 1);
    ds.setValue(row, 1, "Arthur \u00d1and\u00fa");
    ds.setValue(row, 2, new BigDecimal("10.50"));
    ds.setValue(row, 3, Timestamp.valueOf("2024-03-05 10:30:00"));
    ds.setValue(row, 4, Boolean.TRUE);

    row = ds.addRow();
    ds.setValue(row, 0, 2);
    ds.setValue(row, 1, null);
    ds.setValue(row, 2, new BigDecimal("-3"));
    ds.setValue(row, 3, null);
    ds.setValue(row, 4, Boolean.FALSE);

    TestUtil util = getTestUtil();
    WbFile output = new WbFile(util.getBaseDir(), "ventas del mes.xlsx");
    long rows = ExcelQuickExport.export(ds, output);
    assertEquals(2, rows);
    assertTrue(output.exists());

    try (FileInputStream in = new FileInputStream(output); Workbook wb = new XSSFWorkbook(in))
    {
      assertEquals(1, wb.getNumberOfSheets());
      Sheet sheet = wb.getSheetAt(0);
      assertEquals("ventas del mes", sheet.getSheetName());

      // header row
      Row header = sheet.getRow(0);
      assertEquals("id", header.getCell(0).getStringCellValue());
      assertEquals("name", header.getCell(1).getStringCellValue());
      assertEquals("price", header.getCell(2).getStringCellValue());
      assertEquals("created", header.getCell(3).getStringCellValue());
      assertEquals("active", header.getCell(4).getStringCellValue());
      assertNotNull(((XSSFSheet)sheet).getCTWorksheet().getAutoFilter(), "The header should have an auto filter");
      assertEquals(1, sheet.getPaneInformation().getHorizontalSplitTopRow(), "The header row should be fixed");

      // numbers and dates are real numbers and dates, not text
      Row first = sheet.getRow(1);
      assertEquals(CellType.NUMERIC, first.getCell(0).getCellType());
      assertEquals(1.0, first.getCell(0).getNumericCellValue(), 0.0001);
      assertEquals("Arthur \u00d1and\u00fa", first.getCell(1).getStringCellValue());
      assertEquals(CellType.NUMERIC, first.getCell(2).getCellType());
      assertEquals(10.5, first.getCell(2).getNumericCellValue(), 0.0001);
      assertEquals(CellType.NUMERIC, first.getCell(3).getCellType());
      assertTrue(DateUtil.isCellDateFormatted(first.getCell(3)));
      assertEquals(Timestamp.valueOf("2024-03-05 10:30:00"), Timestamp.valueOf(first.getCell(3).getLocalDateTimeCellValue()));

      Row second = sheet.getRow(2);
      assertEquals(-3.0, second.getCell(2).getNumericCellValue(), 0.0001);
      Cell nullName = second.getCell(1);
      assertTrue(nullName == null || nullName.getCellType() == CellType.BLANK);
      assertNull(sheet.getRow(3));
    }
  }

  @Test
  public void testTooManyRows()
  {
    ColumnIdentifier id = new ColumnIdentifier("id", Types.INTEGER);
    ResultInfo info = new ResultInfo(new ColumnIdentifier[] { id });
    DataStore ds = new DataStore(info)
    {
      @Override
      public int getRowCount()
      {
        return ExcelQuickExport.EXCEL_MAX_ROWS;
      }
    };
    WbFile output = new WbFile(getTestUtil().getBaseDir(), "toomany.xlsx");
    assertThrows(IllegalArgumentException.class, () -> ExcelQuickExport.export(ds, output));
    assertFalse(output.exists());
  }
}
