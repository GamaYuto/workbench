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
package workbench.gui.components;

import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.EventQueue;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;

import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTextField;
import javax.swing.UIManager;

import workbench.interfaces.ResultLogger;
import workbench.log.CallerInfo;
import workbench.log.LogMgr;
import workbench.resource.IconMgr;
import workbench.resource.ResourceMgr;
import workbench.resource.Settings;

import workbench.db.WbConnection;

import workbench.gui.WbSwingUtilities;
import workbench.gui.actions.AutoCompletionAction;
import workbench.gui.actions.EscAction;
import workbench.gui.actions.OpenFileAction;
import workbench.gui.sql.*;

import workbench.sql.BatchRunner;
import workbench.sql.ErrorDescriptor;
import workbench.sql.ErrorReportLevel;
import workbench.sql.ExecutionStatus;

import workbench.util.StringUtil;
import workbench.util.WbThread;

public abstract class ExecuteSqlPanel
  extends JPanel
  implements ActionListener, WindowListener
{
  private JDialog window;
  private PlainEditor errorDisplay;
  protected EditorPanel sqlEditor;
  protected final BatchRunner runner;
  protected ErrorDescriptor lastError;
  private EscAction escAction;
  private JSplitPane splitPane;
  private JPanel contentPanel;
  private AutoCompletionAction autoComplete;
  protected int choice = JOptionPane.CANCEL_OPTION;
  private WbStatusLabel statusBar;
  private final String sqlToUse;
  private boolean initialized;
  private Thread runThread;
  private ExecutionStatus execStatus;
  private JTextField timeoutField;

  public ExecuteSqlPanel(WbConnection conn, String sql, String variablePoolId)
  {
    super(new GridBagLayout());
    runner = new BatchRunner();
    runner.setConnection(conn);
    runner.setVariablePoolID(variablePoolId);
    sqlToUse = sql;
  }

  protected void showLastError()
  {
    showError(lastError);
  }

  public void showError(ErrorDescriptor descriptor)
  {
    int caret = 0;
    if (descriptor != null)
    {
      errorDisplay.setText(descriptor.getErrorMessage());
      errorDisplay.setCaretPosition(0);
      if (descriptor.getErrorPosition() > -1)
      {
        caret = descriptor.getErrorPosition();
      }
    }
    sqlEditor.setCaretPosition(caret);
  }

  protected abstract JPanel getToolPanel();
  protected abstract JLabel getLabel();

  protected void closeDialog(int dialogResult)
  {
    choice = dialogResult;
    closeWindow();
  }

  protected void closeWindow()
  {
    if (window == null) return;
    EventQueue.invokeLater(() ->
    {
        window.setVisible(false);
        window.dispose();
    });
  }

  public int getChoice()
  {
    return choice;
  }

  public ErrorDescriptor getError()
  {
    return lastError;
  }

  protected void initUI()
  {
    if (initialized) return;

    errorDisplay = new PlainEditor(WbSwingUtilities.PROP_ERROR_MSG_WRAP, false, false);
    sqlEditor = EditorPanel.createSqlEditor();
    OpenFileAction openFile = sqlEditor.getOpenFileAction();
    sqlEditor.removePopupMenuItem(openFile);
    sqlEditor.showFormatSql();
    sqlEditor.setAllowReformatOnReadonly(true);
    sqlEditor.showFindOnPopupMenu();
    openFile.setEnabled(false);

    statusBar = new WbStatusLabel();
    contentPanel = new JPanel(new BorderLayout());
    contentPanel.add(sqlEditor, BorderLayout.CENTER);
    autoComplete = new AutoCompletionAction(sqlEditor, statusBar);

    sqlEditor.setDatabaseConnection(runner.getConnection());
    autoComplete.setConnection(runner.getConnection());

    if (sqlToUse != null)
    {
      sqlEditor.setText(sqlToUse);
    }

    JLabel lbl = getLabel();
    int borderWidth = 8;

    Font font = null;
    FontMetrics fm = null;
    if (lbl == null)
    {
      font = UIManager.getDefaults().getFont("Label.font");
    }
    else
    {
      font = lbl.getFont();
    }

    fm = statusBar.getFontMetrics(font);
    if (fm != null)
    {
      borderWidth = (int)(fm.getHeight() / 2);
    }

    int gap = IconMgr.getInstance().getSizeForLabel();

    JPanel toolPanel = getToolPanel();

    int vgap = gap / 5;
    GridBagConstraints gc = new GridBagConstraints();

    gc.gridx = 0;
    gc.gridy = 0;
    gc.fill = GridBagConstraints.HORIZONTAL;
    gc.anchor = GridBagConstraints.FIRST_LINE_START;
    gc.insets = new Insets(vgap, borderWidth, vgap, borderWidth);
    gc.weightx = 1.0;
    gc.weighty = 0.0;
    if (lbl != null)
    {
      add(lbl, gc);
    }

    gc.gridy ++;
    gc.weightx = 1.0;
    gc.weighty = 0.9;
    gc.insets = new Insets(lbl == null ? borderWidth : 0, borderWidth, vgap, borderWidth);
    gc.fill = GridBagConstraints.BOTH;
    add(contentPanel, gc);

    GridBagConstraints gcf = new GridBagConstraints();
    gcf.gridx = 0;
    gcf.gridy = 0;
    gcf.anchor = GridBagConstraints.LINE_START;
    gcf.fill = GridBagConstraints.NONE;

    JPanel timeoutPanel = new JPanel(new GridBagLayout());
    JLabel timeoutLabel = new JLabel(ResourceMgr.getString("LblQueryTimeout"));
    timeoutField = new JTextField(6);
    timeoutField .setToolTipText(ResourceMgr.getDescription("LblQueryTimeout"));
    timeoutPanel.add(timeoutLabel, gcf);
    gcf.gridx++;
    gcf.weightx = 1.0;
    gcf.insets = new Insets(0, 5, 0, 0);
    timeoutPanel.add(timeoutField, gcf);

    gc.gridy ++;
    gc.weightx = 1.0;
    gc.weighty = 0.0;
    add(timeoutPanel, gc);

    gc.gridy ++;
    gc.weightx = 1.0;
    gc.weighty = 0.0;
    gc.insets = new Insets(0, borderWidth, gap, borderWidth);
    gc.fill = GridBagConstraints.HORIZONTAL;
    add(statusBar, gc);

    gc.gridy ++;
    gc.insets = new Insets(0, borderWidth, gap / 3, borderWidth);
    add(toolPanel, gc);

    initialized = true;
  }

  public void showErrorLog()
  {
    if (splitPane == null)
    {
      WbSwingUtilities.invoke(() ->
      {
        contentPanel.remove(sqlEditor);
        splitPane = new WbSplitPane(JSplitPane.VERTICAL_SPLIT, true, sqlEditor, errorDisplay);
        contentPanel.add(splitPane, BorderLayout.CENTER);
        contentPanel.invalidate();
        validate();
        doLayout();
        splitPane.setDividerLocation(0.70);
      });
    }
  }

  public void hideErrorLog()
  {
    if (splitPane != null)
    {
      WbSwingUtilities.invoke(() ->
      {
        contentPanel.remove(splitPane);
        splitPane.remove(sqlEditor);
        splitPane.remove(errorDisplay);
        contentPanel.add(sqlEditor, BorderLayout.CENTER);
        splitPane = null;
      });
    }
  }
  protected int getTimeout()
  {
    return StringUtil.getIntValue(timeoutField.getText(), 0);
  }

  public boolean isSuccess()
  {
    return execStatus == ExecutionStatus.Success;
  }

  public void dispose()
  {
    if (autoComplete != null) autoComplete.dispose();
    sqlEditor.dispose();
  }

  protected void setButtonsEnabled(boolean flag)
  {
    autoComplete.setEnabled(flag);
  }

  protected void startSQL()
  {
    runThread = WbThread.startVirtualThread("SqlExecThread", this::runSQL);
  }

  protected void runSQL()
  {
    if (runner.getConnection() == null) return;
    if (runner.isBusy()) return;

    showErrorLog();

    try
    {
      runner.setRowMonitor(statusBar.getMonitor());
      runner.setAbortOnError(true);
      runner.setStoreErrors(false);
      runner.setPrintStatements(false);
      runner.setShowProgress(false);
      runner.setShowTiming(false);
      runner.setStoreErrors(false);
      runner.setShowStatementWithResult(false);
      runner.setShowStatementSummary(false);
      runner.setErrorStatementLogging(ErrorReportLevel.none);
      runner.setQueryTimeout(getTimeout());

      // Make sure nothing is written to system.out
      runner.setMessageLogger(ResultLogger.DEV_NULL_LOGGER);
      runner.getConnection().setBusy(true);

      setButtonsEnabled(false);
      clearError();
      statusBar.setStatusMessage(ResourceMgr.getString("MsgExecutingSql"));

      execStatus = runner.runScript(sqlEditor.getText());

      lastError = runner.getLastError();

      if (isSuccess())
      {
        scriptSuccess();
      }
      else
      {
        scriptError();
      }
    }
    catch (Exception ex)
    {
      // this should not happen
      LogMgr.logError(new CallerInfo(){}, "Could not run SQL script", ex);
      WbSwingUtilities.showErrorMessage(ex.getMessage());
    }
    finally
    {
      runner.getConnection().setBusy(false);
      statusBar.clearStatusMessage();
      runner.done();
      setButtonsEnabled(true);
      runThread = null;
    }
  }

  protected void cancel()
  {
    showStatusMessage(ResourceMgr.getString("MsgCancellingStmt"));

    if (runner != null)
    {
      runner.cancel();
    }

    try
    {
      if (runThread != null)
      {
        runThread.interrupt();
      }
      runThread = null;
    }
    catch (Exception e)
    {
      // ignore
    }
    showStatusMessage("");
  }

  protected void showStatusMessage(String msg)
  {
    statusBar.setStatusMessage(msg);
  }

  protected void scriptError()
  {
    showErrorLog();
    EventQueue.invokeLater(() ->
    {
      showLastError();
      sqlEditor.requestFocusInWindow();
    });
  }

  protected void scriptSuccess()
  {
    WbSwingUtilities.invoke(this::showSuccessMessage);
  }

  protected void clearError()
  {
    errorDisplay.setText("");
  }

  protected void showSuccessMessage()
  {
    errorDisplay.setText(ResourceMgr.getString("TxtScriptFinished"));
  }

  @Override
  public void actionPerformed(ActionEvent e)
  {
    if (e.getSource() == escAction)
    {
      closeDialog(JOptionPane.CANCEL_OPTION);
    }
  }

  protected abstract String getWindowSettingsKey();

  protected void restoreSettings()
  {
    if (window != null && !Settings.getInstance().restoreWindowSize(window, getWindowSettingsKey()))
    {
      window.setSize(640, 480);
    }
  }

  protected void saveSettings()
  {
    if (window != null)
    {
      Settings.getInstance().storeWindowSize(window, getWindowSettingsKey());
    }
  }

  public void showDialog(Window owner, String windowTitle, boolean isModal)
  {
    if (isModal)
    {
      window = new JDialog(owner, windowTitle, Dialog.ModalityType.APPLICATION_MODAL);
    }
    else
    {
      window = new JDialog(owner, windowTitle, Dialog.ModalityType.MODELESS);
    }

    initUI();

    // creating the action will add it to the input map of the dialog
    // which will enable the key
    escAction = new EscAction(window, this);

    // the editor is using its own shortcut handling, so the ESC action
    // also needs to be registered there
    sqlEditor.addKeyBinding(escAction);

    window.getContentPane().add(this);
    restoreSettings();

    window.addWindowListener(this);
    WbSwingUtilities.center(window, owner);
    WbSwingUtilities.requestComponentFocus(window, sqlEditor);
    window.setVisible(true);
    saveSettings();
  }

  @Override
  public void windowOpened(WindowEvent e)
  {
  }

  @Override
  public void windowClosing(WindowEvent e)
  {
  }

  @Override
  public void windowClosed(WindowEvent e)
  {
  }

  @Override
  public void windowIconified(WindowEvent e)
  {
  }

  @Override
  public void windowDeiconified(WindowEvent e)
  {
  }

  @Override
  public void windowActivated(WindowEvent e)
  {
  }

  @Override
  public void windowDeactivated(WindowEvent e)
  {
  }

}
