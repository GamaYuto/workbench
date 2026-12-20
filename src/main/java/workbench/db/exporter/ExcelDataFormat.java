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
package workbench.db.exporter;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.util.StringUtil;

import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CreationHelper;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.Workbook;

/**
 * @author Alessandro Palumbo
 */
class ExcelDataFormat
{
  protected String decimalFormat;
  protected String dateFormat;
  protected String timestampFormat;
  protected String integerFormat;
  protected CellStyle headerCellStyle = null;
  protected CellStyle dateCellStyle = null;
  protected CellStyle tsCellStyle = null;
  protected CellStyle decimalCellStyle = null;
  protected CellStyle integerCellStyle = null;
  protected CellStyle textCellStyle = null;
  protected CellStyle multilineCellStyle = null;
  protected short gridDateFormat;
  protected short gridDecimalFormat;
  protected short gridIntegerFormat;
  protected short gridTsFormat;
  protected String fontName;
  protected short fontSize;
  protected Font customFont;

  ExcelDataFormat(String decFormat, String dtFormat, String intFormat, String tsFormat)
  {
    this.decimalFormat = decFormat;
    this.dateFormat = cleanupDateTimeFormat(dtFormat);
    this.integerFormat = intFormat;
    this.timestampFormat = cleanupDateTimeFormat(tsFormat);
  }

  public void setCustomFont(String fontName, short fontSize)
  {
    this.fontName = fontName;
    this.fontSize = fontSize;
  }

  public String cleanupDateTimeFormat(String format)
  {
    if (format == null) return format;
    if (DateUtil.isADateFormat(0, format)) return format;
    String newFormat = format.replaceAll("\\.[nN]+", "");
    newFormat = newFormat.replaceAll("[QqgkKAVvYL]+", "");
    LogMgr.logWarning(new CallerInfo(){}, "Converted invalid Excel format: \"" + format + "\" to: " + newFormat);
    return newFormat;
  }

  protected void setupWithWorkbook(Workbook wb, boolean useAutofilter)
  {

    if (StringUtil.isNotBlank(fontName))
    {
      try
      {
        customFont = wb.createFont();
        customFont.setFontName(fontName);
        if (fontSize > 0)
        {
          customFont.setFontHeightInPoints(fontSize);
        }
      }
      catch (Exception ex)
      {
        LogMgr.logWarning(new CallerInfo(){}, "Could not set default font " + fontName, ex);
        customFont = null;
      }
    }

    CreationHelper helper = wb.getCreationHelper();
    DataFormat dataFormat = helper.createDataFormat();
    setUpHeader(wb, useAutofilter);
    setUpText(wb);
    setUpDate(wb, dataFormat);
    setUpDecimal(wb, dataFormat);
    setUpInteger(wb, dataFormat);
    setUpTs(wb, dataFormat);
    setUpMultiline(wb);
  }

  private void setFont(CellStyle style)
  {
    if (style != null && customFont != null)
    {
      style.setFont(customFont);
    }
  }

  protected void setUpMultiline(Workbook wb)
  {
    multilineCellStyle = wb.createCellStyle();
    multilineCellStyle.setAlignment(HorizontalAlignment.LEFT);
    multilineCellStyle.setWrapText(true);
    setFont(multilineCellStyle);
  }

  protected void setUpText(Workbook wb)
  {
    textCellStyle = wb.createCellStyle();
    textCellStyle.setAlignment(HorizontalAlignment.LEFT);
    textCellStyle.setWrapText(false);
    setFont(textCellStyle);
  }

  protected void setUpDate(Workbook wb, DataFormat dataFormat)
  {
    dateCellStyle = wb.createCellStyle();
    dateCellStyle.setAlignment(HorizontalAlignment.LEFT);
    gridDateFormat = getFormat(dataFormat, dateFormat);
    dateCellStyle.setDataFormat(gridDateFormat);
    setFont(dateCellStyle);
  }

  protected void setUpDecimal(Workbook wb, DataFormat dataFormat)
  {
    decimalCellStyle = wb.createCellStyle();
    decimalCellStyle.setAlignment(HorizontalAlignment.RIGHT);
    gridDecimalFormat = getFormat(dataFormat, decimalFormat);
    decimalCellStyle.setDataFormat(gridDecimalFormat);
    setFont(decimalCellStyle);
  }

  protected void setUpInteger(Workbook wb, DataFormat dataFormat)
  {
    integerCellStyle = wb.createCellStyle();
    integerCellStyle.setAlignment(HorizontalAlignment.RIGHT);
    gridIntegerFormat = getFormat(dataFormat, integerFormat);
    integerCellStyle.setDataFormat(gridIntegerFormat);
    setFont(integerCellStyle);
  }

  protected void setUpHeader(Workbook wb, boolean useAutoFilter)
  {
    headerCellStyle = wb.createCellStyle();
    Font font = wb.createFont();
    font.setBold(true);
    headerCellStyle.setFont(font);
    if (useAutoFilter)
    {
      headerCellStyle.setAlignment(HorizontalAlignment.LEFT);
    }
    else
    {
      headerCellStyle.setAlignment(HorizontalAlignment.CENTER);
    }
    setFont(headerCellStyle);
  }

  protected void setUpTs(Workbook wb, DataFormat dataFormat)
  {
    tsCellStyle = wb.createCellStyle();
    tsCellStyle.setAlignment(HorizontalAlignment.LEFT);
    gridTsFormat = getFormat(dataFormat, timestampFormat);
    tsCellStyle.setDataFormat(gridTsFormat);
    setFont(tsCellStyle);
  }

  private short getFormat(DataFormat dataFormat, String formatString)
  {
    return dataFormat.getFormat(formatString);
  }
}
