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

import java.sql.Types;

import workbench.storage.DataStore;
import workbench.storage.RowData;

public class ErrorDataStore
  extends DataStore
{
  public static final String ERROR_MARKER = "ERROR_DATASTORE";

  public ErrorDataStore(String errorMessage)
  {
    super(new String[]{"ERROR"}, new int[]{Types.VARCHAR});
    int row = super.addRow();
    setValue(row, 0, errorMessage);
    RowData data = getRow(row);
    data.setUserObject(ERROR_MARKER);
    this.setResultName("Error");
  }

}
