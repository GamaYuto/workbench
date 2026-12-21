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
package workbench.gui.sql;

/**
 * Re-runs the query of a result panel with a different row limit.
 *
 * @see RowLimitBar
 */
public interface LoadMoreHandler
{
  /**
   * Re-run the query that produced the data in the panel.
   *
   * @param panel    the panel to reload
   * @param maxRows  the new row limit, 0 means no limit
   */
  void reloadWithMaxRows(DwPanel panel, int maxRows);
}
