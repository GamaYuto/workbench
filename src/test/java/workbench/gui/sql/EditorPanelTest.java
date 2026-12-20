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

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.resource.Settings;

import workbench.gui.editor.InputHandler;

import workbench.util.EncodingUtil;
import workbench.util.FileUtil;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class EditorPanelTest
  extends WbTestCase
{
  private final TestUtil util;

  @BeforeEach
  public void check()
  {
    Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
  }

  public EditorPanelTest()
  {
    super("EditorPanelTest");
    util = getTestUtil();
  }

  private int writeTestFile(File f, String nl)
    throws IOException
  {
    int count = 100;
    try (Writer w = new OutputStreamWriter(new FileOutputStream(f), "UTF-8"))
    {
      for (int i = 0; i < count; i++)
      {
        w.write("This is test line " + i);
        w.write(nl);
      }
    }
    return count;
  }

  @Test
  public void testSaveFile()
  {
    String dir = util.getBaseDir();
    try
    {
      Settings set = Settings.getInstance();
      EditorPanel p = EditorPanel.createTextEditor();

      set.setExternalEditorLineEnding(Settings.UNIX_LINE_TERMINATOR_PROP_VALUE);

      ActionEvent evt = new ActionEvent(p, 1, "break");
      p.setAutoIndent(false);
      p.appendText("Line1");

      ActionListener insert = new InputHandler.InsertBreak();
      insert.actionPerformed(evt);
      p.appendText("Line2");
      insert.actionPerformed(evt);
      p.appendText("Line3");
      insert.actionPerformed(evt);

      File f = new File(dir, "editor_unx.txt");
      f.delete();
      p.saveFile(f, "UTF-8", "\n");

      Reader r = EncodingUtil.createReader(f, "UTF-8");
      String content = FileUtil.readCharacters(r);
      f.delete();

      int pos = content.indexOf("Line2\n");
      assertEquals(6, pos);

      set.setExternalEditorLineEnding(Settings.DOS_LINE_TERMINATOR_PROP_VALUE);

      f = new File(dir, "editor_dos.txt");
      f.delete();
      p.saveFile(f, "UTF-8", "\r\n");
      r = EncodingUtil.createReader(f, "UTF-8");
      content = FileUtil.readCharacters(r);

      pos = content.indexOf("Line2\r\n");
      assertEquals(7, pos);
    }
    catch (Exception e)
    {
      e.printStackTrace();
      fail("Error loading file");
    }
  }

  @Test
  public void testReadFile()
  {
    String dir = util.getBaseDir();
    File f = new File(dir, "editor.txt");

    try
    {
      Settings set = Settings.getInstance();
      //set.setInternalEditorLineEnding(Settings.UNIX_LINE_TERMINATOR_PROP_VALUE);
      EditorPanel p = EditorPanel.createTextEditor();
      int lines = writeTestFile(f, "\n");

      p.readFile(f, "UTF-8");
      assertTrue(p.hasFileLoaded());
      assertEquals(lines + 1, p.getLineCount());

      p.dispose();

      set.setInternalEditorLineEnding(Settings.DOS_LINE_TERMINATOR_PROP_VALUE);
      p = EditorPanel.createTextEditor();
      lines = writeTestFile(f, "\r\n");

      p.readFile(f, "UTF-8");
      assertTrue(p.hasFileLoaded());
      assertEquals(lines + 1, p.getLineCount());
    }
    catch (Exception e)
    {
      e.printStackTrace();
      fail("Error loading file");
    }
  }

}
