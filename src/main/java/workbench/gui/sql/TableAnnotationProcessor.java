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

import java.util.ArrayList;
import java.util.List;

import javax.swing.SwingUtilities;

import workbench.resource.GuiSettings;

import workbench.gui.MainWindow;
import workbench.gui.PanelReloader;
import workbench.gui.WbSwingUtilities;
import workbench.gui.components.RowHeightOptimizer;
import workbench.gui.components.WbMenu;
import workbench.gui.components.WbTable;
import workbench.gui.macros.MacroMenuBuilder;

import workbench.storage.DataStore;

import workbench.sql.annotations.ColumnFilterAnnotation;
import workbench.sql.annotations.KeepResultAnnotation;
import workbench.sql.annotations.MacroAnnotation;
import workbench.sql.annotations.OptimizeRowHeightAnnotation;
import workbench.sql.annotations.ReadOnlyAnnotation;
import workbench.sql.annotations.RefreshAnnotation;
import workbench.sql.annotations.ScrollAnnotation;
import workbench.sql.annotations.WbAnnotation;
import workbench.sql.macros.MacroManager;
import workbench.sql.macros.MacroStorage;

import workbench.util.StringUtil;

public class TableAnnotationProcessor
{
  public void handleAnnotations(PanelReloader reloader, DwPanel panel, AutomaticRefreshMgr refreshMgr)
  {
    if (panel == null) return;
    WbTable tbl = panel.getTable();
    if (tbl == null) return;

    DataStore ds = tbl.getDataStore();
    if (ds == null) return;

    String sql = ds.getGeneratingSql();
    if (StringUtil.isEmpty(sql)) return;

    List<WbAnnotation> annotations = WbAnnotation.readAllAnnotations(sql,
                                                  new ScrollAnnotation(), new MacroAnnotation(),
                                                  new RefreshAnnotation(), new OptimizeRowHeightAnnotation(),
                                                  new KeepResultAnnotation(), new ReadOnlyAnnotation(),
                                                  new ColumnFilterAnnotation());

    List<MacroAnnotation> macros = new ArrayList<>();

    boolean optimizeRowHeight = ds.getOptimizeRowHeight();
    int rowHeightLines = optimizeRowHeight ? GuiSettings.getAutRowHeightMaxLines() : -1;
    boolean doScroll = false;
    boolean scrollToEnd = false;
    int line = -1;

    MainWindow main = (MainWindow) SwingUtilities.getWindowAncestor(tbl);

    MacroStorage macroMgr = MacroManager.getInstance().getMacros(main.getMacroClientId());

    for (WbAnnotation annotation : annotations)
    {
      if (annotation.is(ScrollAnnotation.ANNOTATION))
      {
        doScroll = true;
        String scrollValue = annotation.getValue();
        if (scrollValue != null)
        {
          scrollToEnd = ScrollAnnotation.scrollToEnd(scrollValue);
          line = ScrollAnnotation.scrollToLine(scrollValue);
        }
      }
      else if (annotation.is(OptimizeRowHeightAnnotation.ANNOTATION))
      {
        optimizeRowHeight = true;
        rowHeightLines = ((OptimizeRowHeightAnnotation)annotation).getMaxLines();
      }
      else if (refreshMgr != null && annotation.is(RefreshAnnotation.ANNOTATION))
      {
        String interval = annotation.getValue();
        refreshMgr.addRefresh(reloader, panel, interval);
      }
      else if (annotation.is(MacroAnnotation.ANNOTATION))
      {
        MacroAnnotation macro = (MacroAnnotation)annotation;
        String macroName = macro.getMacroName();
        if (macroName != null && macroMgr.getMacro(macroName) != null)
        {
          macros.add(macro);
        }
      }
      else if (annotation.is(KeepResultAnnotation.ANNOTATION))
      {
        panel.setLocked(true);
      }
      else if (annotation.is(ReadOnlyAnnotation.ANNOTATION))
      {
        panel.setReadOnly(true);
      }
      else if (annotation.is(ColumnFilterAnnotation.ANNOTATION))
      {
        tbl.setColumnFilterVisible(true);

        // if the annotation contains the table, the rows are searched in the database
        String tableExpression = StringUtil.trimToNull(annotation.getValue());
        if (reloader != null && tableExpression != null)
        {
          tbl.setColumnFilterServerSearch(new TableDataSearch(reloader, panel, tableExpression));
        }
      }
    }

    if (macros.size() > 0)
    {
      try
      {
        MacroMenuBuilder builder = new MacroMenuBuilder();
        WbMenu menu = builder.buildDataMacroMenu(main, tbl, macros);
        tbl.addMacroMenu(menu);
      }
      catch (Exception ex)
      {
        // ignore
      }
    }

    if (optimizeRowHeight)
    {
      RowHeightOptimizer optimizer = new RowHeightOptimizer(tbl);
      optimizer.optimizeAllRows(rowHeightLines);
    }

    if (doScroll)
    {
      final int targetLine;
      if (scrollToEnd)
      {
        targetLine = tbl.getRowCount() - 1;
      }
      else if (line > 0)
      {
        targetLine = line - 1;
      }
      else
      {
        targetLine = 0;
      }

      // For FlatLaf it is necessary to postpone the scrolling
      WbSwingUtilities.invokeLater(() ->
      {
        tbl.scrollToRow(targetLine);
      });
    }

  }
}
