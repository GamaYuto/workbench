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
package workbench.gui.actions;

import java.awt.Frame;
import java.awt.Window;
import java.awt.event.ActionEvent;

import javax.swing.SwingUtilities;

import workbench.resource.ResourceMgr;
import workbench.resource.Settings;

import workbench.db.DBID;
import workbench.db.WbConnection;
import workbench.db.explain.ExplainPlan;
import workbench.db.explain.ExplainRunner;

import workbench.gui.WbSwingUtilities;
import workbench.gui.explain.ExplainPlanWindow;
import workbench.gui.sql.EditorPanel;
import workbench.gui.sql.SqlPanel;

import workbench.sql.parser.ScriptParser;

import workbench.util.SqlUtil;
import workbench.util.StringUtil;

/**
 * Display the execution plan of the current statement as a tree.
 *
 * The statement is not executed (unless the user explicitly asks for EXPLAIN ANALYZE in the window).
 *
 * @see ExplainPlanWindow
 */
public class ExplainPlanAction
  extends WbAction
{
  private final SqlPanel display;

  public ExplainPlanAction(SqlPanel panel)
  {
    super();
    this.display = panel;
    setMenuItemName(ResourceMgr.MNU_TXT_SQL);
    initMenuDefinition("MnuTxtExplainPlan");
    checkEnabled();
  }

  public void checkEnabled()
  {
    setEnabled(display.getConnection() != null);
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    WbConnection conn = display.getConnection();
    if (conn == null) return;

    if (!ExplainRunner.isSupported(conn))
    {
      WbSwingUtilities.showMessage(display, ResourceMgr.getString("MsgExplainNotSupported"));
      return;
    }

    String sql = getCurrentStatement(conn);
    if (StringUtil.isBlank(sql))
    {
      WbSwingUtilities.showMessage(display, ResourceMgr.getString("MsgExplainNoStatement"));
      return;
    }

    if (!ExplainRunner.isExplainable(conn, sql))
    {
      String key = ExplainRunner.isExplainable(sql) && !ExplainRunner.supportsAnalyze(conn) ? "MsgExplainOnlyQueries" : "MsgExplainNotExplainable";
      WbSwingUtilities.showMessage(display, ResourceMgr.getString(key));
      return;
    }

    sql = SqlUtil.trimSemicolon(sql.trim());
    ExplainRunner runner = new ExplainRunner();

    ExplainPlanWindow.PlanSource source = new ExplainPlanWindow.PlanSource()
    {
      @Override
      public ExplainPlan load(String statement, boolean analyze)
        throws Exception
      {
        WbConnection current = display.getConnection();
        if (current == null) throw new IllegalStateException(ResourceMgr.getString("TxtNotConnected"));
        if (display.isConnectionBusy())
        {
          throw new IllegalStateException(ResourceMgr.getString("ErrConnectionBusy"));
        }

        try
        {
          display.setBusy(true);
          display.fireDbExecStart();
          return runner.explain(current, statement, analyze);
        }
        finally
        {
          display.fireDbExecEnd();
          display.setBusy(false);
        }
      }

      @Override
      public void cancel()
      {
        runner.cancel();
      }
    };

    Window parent = SwingUtilities.getWindowAncestor(display);
    Frame owner = (parent instanceof Frame f) ? f : null;
    boolean analyzeAllowed = ExplainRunner.supportsAnalyze(conn) && ExplainRunner.isSafeToAnalyze(sql);
    ExplainPlanWindow window = new ExplainPlanWindow(owner, sql, source, analyzeAllowed);
    window.setVisible(true);
    window.explain(false);
  }

  /**
   * The selected text, or if nothing is selected, the statement where the cursor is located.
   */
  private String getCurrentStatement(WbConnection conn)
  {
    EditorPanel editor = display.getEditor();
    if (editor == null) return null;

    if (editor.isTextSelected())
    {
      return editor.getSelectedText();
    }

    String script = editor.getText();
    if (StringUtil.isBlank(script)) return null;

    ScriptParser parser = new ScriptParser(script, DBID.fromID(conn.getDbId()));
    parser.setAlternateDelimiter(conn.getAlternateDelimiter());
    parser.setCheckEscapedQuotes(Settings.getInstance().useNonStandardQuoteEscaping(conn.getDbId()));
    parser.setEmptyLineIsDelimiter(Settings.getInstance().getEmptyLineIsDelimiter());

    int index = parser.getCommandIndexAtCursorPos(editor.getCaretPosition());
    if (index < 0) return null;
    return parser.getCommand(index);
  }
}
