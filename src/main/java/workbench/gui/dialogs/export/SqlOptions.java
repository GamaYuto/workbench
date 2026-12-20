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

import java.util.List;

import workbench.db.exporter.BlobMode;
import workbench.db.exporter.ExportType;

public interface SqlOptions
{
  boolean getUseMultiRowInserts();
  boolean getCreateTable();
  boolean ignoreIdentityColumns();
  void setCreateTable(boolean flag);
  void setCommitEvery(int value);
  int getCommitEvery();
  ExportType getExportType();
  void setExportType(ExportType type);
  String getAlternateUpdateTable();
  void setAlternateUpdateTable(String table);
  List<String> getKeyColumns();
  String getDateLiteralType();
  BlobMode getBlobMode();
  void setBlobMode(BlobMode mode);
  String getMergeType();
}
