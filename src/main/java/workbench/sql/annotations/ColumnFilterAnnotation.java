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
package workbench.sql.annotations;

/**
 * An annotation to display the row with the filter boxes below the column headers of the result.
 *
 * Example: <code>-- @WbColumnFilter</code>
 *
 * @see workbench.gui.components.ColumnFilterRow
 */
public class ColumnFilterAnnotation
  extends WbAnnotation
{
  public static final String ANNOTATION = "WbColumnFilter";

  public ColumnFilterAnnotation()
  {
    super(ANNOTATION);
  }

  @Override
  public boolean needsValue()
  {
    return false;
  }

}
