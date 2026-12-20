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

public interface SpreadSheetOptions
{
  String getPageTitle();
  void setPageTitle(String title);
  boolean getExportHeaders();
  void setExportHeaders(boolean flag);
  boolean getCreateInfoSheet();
  void setCreateInfoSheet(boolean flag);
  boolean getCreateFixedHeaders();
  void setCreateFixedHeaders(boolean flag);
  boolean getCreateAutoFilter();
  void setCreateAutoFilter(boolean flag);
  boolean getOptimizeColumns();
  void setOptimizeColumns(boolean flag);
  boolean getIncludeComments();

  default boolean getFixedDigits()
  {
    return false;
  }

  default int getMaxDigits()
  {
    return 0;
  }

  default String getDecimalSymbol()
  {
    return ".";
  }
}
