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
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.KeyStroke;

import workbench.ai.AiSettings;
import workbench.ai.AssistantSession;
import workbench.resource.PlatformShortcuts;
import workbench.resource.ResourceMgr;

import workbench.db.WbConnection;

import workbench.gui.WbSwingUtilities;
import workbench.gui.ai.AiAssistantDialog;
import workbench.gui.ai.EditorInserter;
import workbench.gui.sql.EditorPanel;
import workbench.gui.sql.SqlPanel;

/**
 * Opens the AI assistant: the user describes what is needed and the SQL is written into the editor.
 * <br/>
 * The SQL is only inserted into the editor, it is never run automatically.
 *
 * @see AiAssistantDialog
 */
public class AiAssistantAction
  extends WbAction
{
  private final SqlPanel display;
  private AssistantSession session;
  private String pendingRequest;

  public AiAssistantAction(SqlPanel panel)
  {
    super();
    this.display = panel;
    initMenuDefinition("MnuTxtAiAssistant", KeyStroke.getKeyStroke(KeyEvent.VK_I, PlatformShortcuts.getDefaultModifier() | InputEvent.SHIFT_DOWN_MASK));
    setIcon("ai-assistant");
    setMenuItemName(ResourceMgr.MNU_TXT_SQL);
    checkEnabled();
  }

  public void checkEnabled()
  {
    setEnabled(display.getConnection() != null);
  }

  /**
   * Called when the connection of the tab changes. If the assistant is set up (there is a key), the structure
   * of the database is read in the background, so that the assistant does not have to wait for it later.
   * The assistant uses its own connection for this, the connection of the user is not used.
   */
  public void connectionChanged()
  {
    checkEnabled();
    releaseSession();

    WbConnection conn = display.getConnection();
    if (conn == null) return;
    if (AiSettings.isPreloadEnabled() && AiSettings.hasAnyKey())
    {
      session = AssistantSession.acquire(conn);
      if (session != null) session.preload();
    }
  }

  @Override
  public void dispose()
  {
    releaseSession();
    super.dispose();
  }

  private void releaseSession()
  {
    if (session != null)
    {
      AssistantSession.release(session);
      session = null;
    }
  }

  @Override
  public void executeAction(ActionEvent e)
  {
    WbConnection conn = display.getConnection();
    if (conn == null) return;

    // the assistant works with its own connection, so it can also be used while a statement is running
    if (session == null)
    {
      session = AssistantSession.acquire(conn);
      if (session == null) return;
    }
    session.preload();

    EditorPanel editor = display.getEditor();
    Frame owner = WbSwingUtilities.getParentFrame(display);

    // A selected part of a statement grows to the complete statement: the AI gets the whole statement
    // and replacing it does not leave a rest of the old statement behind.
    boolean hadSelection = editor.isTextSelected();
    int selectionStart = editor.getSelectionStart();
    int selectionEnd = editor.getSelectionEnd();
    EditorInserter.selectWholeStatements(editor, conn);

    AiAssistantDialog dialog = new AiAssistantDialog(owner, session, editor.getSelectedText(), pendingRequest);
    pendingRequest = null;

    AiAssistantDialog.Outcome outcome = dialog.showDialog();
    if (outcome == null || outcome.isOpenSettings())
    {
      if (hadSelection) editor.select(selectionStart, selectionEnd);
    }
    if (outcome == null) return;

    if (outcome.isOpenSettings())
    {
      // the request is kept, so the user does not have to write it again
      pendingRequest = outcome.getRequest();
      OptionsDialogAction.showOptionsDialog();
      return;
    }

    String text = outcome.getSql().toEditorText(outcome.getRequest(), ResourceMgr.getString("MsgAiHeaderComment"), ResourceMgr.getString("MsgAiWarnChanges"));
    EditorInserter.insert(editor, text, outcome.isReplaceSelection(), conn);
    editor.requestFocusInWindow();

    if (outcome.getSql().changesData())
    {
      WbSwingUtilities.showMessage(editor, ResourceMgr.getString("MsgAiWarnChangesDialog").replace("\\n", "\n"));
    }
  }
}
