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
package workbench.gui.dbobjects;

import java.awt.BorderLayout;
import java.awt.EventQueue;
import java.awt.Window;
import java.awt.event.WindowListener;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

import workbench.interfaces.ScriptGenerationMonitor;
import workbench.interfaces.Scripter;
import workbench.interfaces.ScripterOutput;
import workbench.resource.ResourceMgr;
import workbench.resource.Settings;

import workbench.db.WbConnection;

import workbench.gui.WbSwingUtilities;
import workbench.gui.components.RunningJobIndicator;
import workbench.gui.components.WbStatusLabel;

import workbench.util.StringUtil;
import workbench.util.WbThread;

public class ObjectScripterUI
  extends JPanel
  implements WindowListener, ScriptGenerationMonitor, ScripterOutput
{
  protected Scripter scripter;
  protected JLabel statusMessage;
  protected final DbObjectSourcePanel sourcePanel;
  protected JFrame window;
  private boolean isRunning;
  private final Object runMonitor = new Object();
  private String mainObject;

  public ObjectScripterUI(Scripter script)
  {
    super(new BorderLayout());
    scripter = script;
    scripter.setProgressMonitor(this);
    scripter.setTextOutput(this);

    statusMessage = new WbStatusLabel();
    add(this.statusMessage, BorderLayout.SOUTH);
    sourcePanel = new DbObjectSourcePanel();
    sourcePanel.allowReformat();
    sourcePanel.setAllowEditing(true);
    sourcePanel.setConfirmExecution(false);
    sourcePanel.setShowTransactionControl(true);
    add(sourcePanel, BorderLayout.CENTER);
  }

  public void setAllowEditing(boolean flag)
  {
    this.sourcePanel.setAllowEditing(flag);
  }

  public void setDbConnection(WbConnection con)
  {
    sourcePanel.setDatabaseConnection(con);
  }

  private void setRunning(boolean flag)
  {
    synchronized (runMonitor)
    {
      this.isRunning = flag;
    }
  }

  private boolean isRunning()
  {
    synchronized (runMonitor)
    {
      return this.isRunning;
    }
  }

  @Override
  public void append(final CharSequence text)
  {
    if (text == null) return;

    WbSwingUtilities.invoke(() ->
    {
      sourcePanel.appendText(text.toString());
    });
  }

  @Override
  public String getSummary()
  {
    return "";
  }

  public void setScriptObjectName(String name)
  {
    mainObject = name;
  }

  private void startScripting()
  {
    if (this.isRunning()) return;

    if (!WbSwingUtilities.isConnectionIdle(this, scripter.getCurrentConnection()))
    {
      return;
    }

    WbThread.startVirtualThread("ObjectScripter Thread", () ->
    {
      String baseTitle = window.getTitle();
      try
      {
        setRunning(true);
        window.setTitle(RunningJobIndicator.TITLE_PREFIX + baseTitle);
        scripter.generateScript();
      }
      finally
      {
        window.setTitle(StringUtil.coalesce(mainObject, baseTitle));
        setRunning(false);
        EventQueue.invokeLater(() ->
        {
          statusMessage.setText(StringUtil.EMPTY_STRING);
          sourcePanel.setCaretPosition(0, false);
          sourcePanel.resetUndo();
        });
      }
    });
  }

  @Override
  public void setCurrentObject(String currentObject, int current, int total)
  {
    WbSwingUtilities.invoke(() ->
    {
      if (current > 0 && total > 0)
      {
        statusMessage.setText(currentObject + " (" + current + "/" + total + ")");
      }
      else
      {
        statusMessage.setText(StringUtil.coalesce(currentObject,""));
      }
    });
  }

  public void show(Window aParent)
  {
    if (this.window == null)
    {
      this.window = new JFrame(ResourceMgr.getString("TxtWindowTitleGeneratedScript"));
      this.window.getContentPane().setLayout(new BorderLayout());
      this.window.getContentPane().add(this, BorderLayout.CENTER);
      ResourceMgr.setWindowIcons(window, "script");
      if (!Settings.getInstance().restoreWindowSize(this.window, ObjectScripterUI.class.getName()))
      {
        this.window.setSize(500,400);
      }

      if (!Settings.getInstance().restoreWindowPosition(this.window, ObjectScripterUI.class.getName()))
      {
        WbSwingUtilities.center(this.window, aParent);
      }
      this.window.addWindowListener(this);
    }
    this.window.setVisible(true);
    this.startScripting();
  }

  @Override
  public void windowActivated(java.awt.event.WindowEvent e)
  {
  }

  @Override
  public void windowClosed(java.awt.event.WindowEvent e)
  {
  }

  private void cancel()
  {
    WbThread t = new WbThread("Scripter Cancel")
    {
      @Override
      public void run()
      {
        try
        {
          WbSwingUtilities.showWaitCursor(window);
          statusMessage.setText(ResourceMgr.getString("MsgCancelling"));
          Thread.yield();
          scripter.cancel();
        }
        catch (Throwable ex)
        {
          ex.printStackTrace();
        }
        finally
        {
          WbSwingUtilities.showDefaultCursor(window);
        }
        scripter = null;
        setRunning(false);
        closeWindow();
      }
    };
    t.start();
  }

  protected void closeWindow()
  {
    if (isRunning()) return;
    Settings.getInstance().storeWindowPosition(this.window, ObjectScripterUI.class.getName());
    Settings.getInstance().storeWindowSize(this.window, ObjectScripterUI.class.getName());
    this.window.setVisible(false);
    this.window.dispose();
  }

  @Override
  public void windowClosing(java.awt.event.WindowEvent e)
  {
    if (this.isRunning())
    {
      cancel();
      return;
    }
    closeWindow();
  }

  @Override
  public void windowDeactivated(java.awt.event.WindowEvent e)
  {
  }

  @Override
  public void windowDeiconified(java.awt.event.WindowEvent e)
  {
  }

  @Override
  public void windowIconified(java.awt.event.WindowEvent e)
  {
  }

  @Override
  public void windowOpened(java.awt.event.WindowEvent e)
  {
    this.sourcePanel.requestFocusInWindow();
  }

}
