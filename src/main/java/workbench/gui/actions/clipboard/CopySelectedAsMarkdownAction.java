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
package workbench.gui.actions.clipboard;

import workbench.resource.ResourceMgr;

import workbench.db.exporter.ExportType;

import workbench.gui.components.WbTable;

/**
 * Action to copy the selected rows of a table to the clipboard as a Markdown table.
 *
 * @see workbench.gui.components.ClipBoardCopier
 */
public class CopySelectedAsMarkdownAction
  extends CopyAsTextFormatAction
{
  public CopySelectedAsMarkdownAction(WbTable table)
  {
    super(table, ExportType.MARKDOWN, true);
    this.initMenuDefinition("MnuTxtCopySelectedAsMarkdown", null);
    this.setMenuItemName(ResourceMgr.MNU_TXT_COPY_SELECTED);
    this.setEnabled(false);
  }
}
