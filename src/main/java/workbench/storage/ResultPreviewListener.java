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
package workbench.storage;

/**
 * Receives a first part of a result while the rest of the rows is still being retrieved.
 *
 * <p>The listener is called from the thread that retrieves the data, so implementations
 * that update the GUI must switch to the EDT themselves.</p>
 *
 * @see DataStore#setPreviewListener(ResultPreviewListener, int)
 */
public interface ResultPreviewListener
{
  /**
   * Called once, when the configured number of rows has been retrieved and more rows are expected.
   *
   * @param preview  a separate (read only) DataStore that contains a copy of the rows retrieved so far
   */
  void previewAvailable(DataStore preview);
}
