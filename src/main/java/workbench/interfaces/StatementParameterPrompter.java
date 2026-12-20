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
package workbench.interfaces;

import workbench.sql.preparedstatement.StatementParameters;

public interface StatementParameterPrompter
{
  /**
   * Prompt the user for values of the named parameters.
   *
   * @param parms the parameters identified by the caller
   * @param showNames true if then parameter names should be displayed to the user
   */
  boolean showParameterDialog(final StatementParameters parms, final boolean showNames);
}
