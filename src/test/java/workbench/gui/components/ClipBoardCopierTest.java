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

import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Types;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.resource.GuiSettings;
import workbench.resource.MultiRowInserts;
import workbench.resource.Settings;

import workbench.db.ColumnIdentifier;
import workbench.db.IndexColumn;
import workbench.db.PkDefinition;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;
import workbench.db.exporter.ExportType;

import workbench.storage.DataStore;
import workbench.storage.ResultInfo;

import workbench.sql.parser.ScriptParser;

import workbench.util.CollectionUtil;
import workbench.util.SqlUtil;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ClipBoardCopierTest
  extends WbTestCase
{
  public ClipBoardCopierTest()
  {
    super("ClipBoardCopierTest");
  }

  private DataStore createDataStore()
  {
    ColumnIdentifier id = new ColumnIdentifier("id", Types.INTEGER);
    id.setIsPkColumn(true);
    ColumnIdentifier fname = new ColumnIdentifier("firstname", Types.VARCHAR);
    ColumnIdentifier lname = new ColumnIdentifier("lastname", Types.VARCHAR);
    ResultInfo info = new ResultInfo(new ColumnIdentifier[] {id, fname, lname});

    IndexColumn col = new IndexColumn("id", 1);
    PkDefinition pk = new PkDefinition("pk_person", CollectionUtil.arrayList(col));
    TableIdentifier tbl = new TableIdentifier("person");
    tbl.setPrimaryKey(pk);

    info.setUpdateTable(tbl);
    DataStore ds = new DataStore(info);
    int row = ds.addRow();
    ds.setValue(row, 0, 1);
    ds.setValue(row, 1, "Arthur");
    ds.setValue(row, 2, "Dent");

    row = ds.addRow();
    ds.setValue(row, 0, 2);
    ds.setValue(row, 1, "Ford");
    ds.setValue(row, 2, "Prefect");

    ds.setUpdateTableToBeUsed(tbl);
    return ds;
  }

  @Test
  public void testCopyAsSqlInsert()
    throws Exception
  {
    final Clipboard testClip = new TestClipboard("testCopyAsSqlInsert");
    try
    {
      GuiSettings.setDisplayNullString("<[NULL]>");
      DataStore ds = createDataStore();
      int row = ds.addRow();
      ds.setValue(row, 0, 1);
      ds.setValue(row, 1, "Marvin");
      ds.setValue(row, 2, null);

      ClipBoardCopier copier = new ClipBoardCopier(ds)
      {
        @Override
        protected Clipboard getClipboard()
        {
          return testClip;
        }
      };
      String sql = copier.createSqlString(ExportType.SQL_INSERT, false, false);
      ScriptParser p = new ScriptParser(sql);
      assertEquals(3, p.getSize());

      String verb = SqlUtil.getSqlVerb(p.getCommand(0));
      assertEquals("INSERT", verb);
      assertTrue(p.getCommand(0).contains("'Arthur'"));
      assertTrue(p.getCommand(1).contains("'Ford'"));
      assertFalse(sql.contains("<[NULL]>"));
    }
    finally
    {
      GuiSettings.setDisplayNullString(null);
    }
  }

  @Test
  public void testCopyIdentityAsInsert()
    throws Exception
  {
    final Clipboard testClip = new TestClipboard("testCopyIdentityAsInsert");

    TestUtil util = getTestUtil();
    WbConnection conn = util.getHSQLConnection("clipboard");

    TestUtil.executeScript(conn,
      "create table foo (id integer generated always as identity);\n" +
      "insert into foo values (default), (default);\n" +
      "commit;\n");

    boolean check = Settings.getInstance().getCheckEditableColumns();
    boolean identity = Settings.getInstance().getGenerateInsertIgnoreIdentity();
    boolean format = Settings.getInstance().getDoFormatInserts();
    MultiRowInserts insertType = Settings.getInstance().getUseMultirowInsertForClipboard();
    try
    {
      Settings.getInstance().setCheckEditableColumns(false);
      Settings.getInstance().setGenerateInsertIgnoreIdentity(false);
      Settings.getInstance().setDoFormatInserts(false);
      Settings.getInstance().setUseMultirowInsertForClipboard(MultiRowInserts.never);
      Statement stmt = conn.createStatement();
      ResultSet rs = stmt.executeQuery("select * from foo order by id");
      DataStore ds = new DataStore(rs, true);
      ds.setOriginalConnection(conn);
      ds.setUpdateTable(new TableIdentifier("FOO"));
      ClipBoardCopier copier = new ClipBoardCopier(ds)
      {
        @Override
        protected Clipboard getClipboard()
        {
          return testClip;
        }
      };
      String sql = copier.createSqlString(ExportType.SQL_INSERT, false, false);

      ScriptParser parser = new ScriptParser(sql);
      int size = parser.getSize();
      assertEquals(2, size);
      assertEquals("INSERT INTO FOO (ID) VALUES (0)", parser.getCommand(0));
      assertEquals("INSERT INTO FOO (ID) VALUES (1)", parser.getCommand(1));
    }
    finally
    {
      Settings.getInstance().setCheckEditableColumns(check);
      Settings.getInstance().setGenerateInsertIgnoreIdentity(identity);
      Settings.getInstance().setDoFormatInserts(format);
      Settings.getInstance().setUseMultirowInsertForClipboard(insertType);
      TestUtil.executeScript(conn, "drop table foo;");
    }
  }

  @Test
  public void testCopyReadOnlyColumns()
    throws Exception
  {
    final Clipboard testClip = new TestClipboard("testCopyReadOnlyColumns");

    TestUtil util = getTestUtil();
    WbConnection conn = util.getHSQLConnection("clipboard");

    TestUtil.executeScript(conn,
      "create table foo (id integer generated always as identity, c1 integer, c2 integer);\n" +
      "insert into foo values (default,1,1), (default,2,2);\n" +
      "commit;\n");

    boolean check = Settings.getInstance().getCheckEditableColumns();
    boolean identity = Settings.getInstance().getGenerateInsertIgnoreIdentity();
    boolean format = Settings.getInstance().getDoFormatInserts();
    MultiRowInserts insertType = Settings.getInstance().getUseMultirowInsertForClipboard();
    try
    {
      Settings.getInstance().setCheckEditableColumns(false);
      Settings.getInstance().setDoFormatInserts(false);
      Settings.getInstance().setGenerateInsertIgnoreIdentity(true);
      Settings.getInstance().setUseMultirowInsertForClipboard(MultiRowInserts.never);
      Statement stmt = conn.createStatement();
      ResultSet rs = stmt.executeQuery("select * from foo order by id");
      DataStore ds = new DataStore(rs, true);
      ds.setOriginalConnection(conn);
      ds.setUpdateTable(new TableIdentifier("FOO"));
      ds.getResultInfo().getColumn(1).setReadonly(true);
      ds.getResultInfo().getColumn(2).setReadonly(true);

      ClipBoardCopier copier = new ClipBoardCopier(ds)
      {
        @Override
        protected Clipboard getClipboard()
        {
          return testClip;
        }
      };

      String sql = copier.createSqlString(ExportType.SQL_INSERT, false, false);

      ScriptParser parser = new ScriptParser(sql);
      int size = parser.getSize();
      assertEquals(2, size);
      assertEquals("INSERT INTO FOO (C1,C2) VALUES (1,1)", parser.getCommand(0));
      assertEquals("INSERT INTO FOO (C1,C2) VALUES (2,2)", parser.getCommand(1));

      Settings.getInstance().setGenerateInsertIgnoreIdentity(false);
      Settings.getInstance().setCheckEditableColumns(true);
      sql = copier.createSqlString(ExportType.SQL_INSERT, false, false);
      parser = new ScriptParser(sql);
      size = parser.getSize();
      assertEquals(2, size);
      assertEquals("INSERT INTO FOO (ID) VALUES (0)", parser.getCommand(0));
      assertEquals("INSERT INTO FOO (ID) VALUES (1)", parser.getCommand(1));
    }
    finally
    {
      Settings.getInstance().setCheckEditableColumns(check);
      Settings.getInstance().setGenerateInsertIgnoreIdentity(identity);
      Settings.getInstance().setDoFormatInserts(format);
      Settings.getInstance().setUseMultirowInsertForClipboard(insertType);
      TestUtil.executeScript(conn, "drop table foo;");
    }
  }

  @Test
  public void testCopyAsSqlDeleteInsert()
    throws Exception
  {
    final Clipboard testClip = new TestClipboard("testCopyAsSqlDeleteInsert");

    ClipBoardCopier copier = new ClipBoardCopier(createDataStore())
    {
      @Override
      protected Clipboard getClipboard()
      {
        return testClip;
      }
    };

    copier.doCopyAsSql(ExportType.SQL_DELETE_INSERT, false, false);

    Transferable contents = testClip.getContents(copier);
    assertNotNull(contents);

    Object data = contents.getTransferData(DataFlavor.stringFlavor);
    assertNotNull(data);
    assertTrue(data instanceof String);
    ScriptParser p = new ScriptParser((String)data);
    assertEquals(4, p.getSize());
    assertEquals("DELETE", SqlUtil.getSqlVerb(p.getCommand(0)));
    assertEquals("DELETE", SqlUtil.getSqlVerb(p.getCommand(2)));
    assertEquals("INSERT", SqlUtil.getSqlVerb(p.getCommand(1)));
    assertEquals("INSERT", SqlUtil.getSqlVerb(p.getCommand(3)));
  }

  @Test
  public void testCopyAsSqlUpdate()
    throws Exception
  {
    DataStore ds = createDataStore();
    assertTrue(ds.hasPkColumns());

    final Clipboard testClip = new TestClipboard("testCopyAsSqlUpdate");

    ClipBoardCopier copier = new ClipBoardCopier(ds)
    {
      @Override
      protected Clipboard getClipboard()
      {
        return testClip;
      }
    };
    copier.doCopyAsSql(ExportType.SQL_UPDATE, false, false);
    Transferable contents = testClip.getContents(copier);
    assertNotNull(contents);

    Object data = contents.getTransferData(DataFlavor.stringFlavor);
    assertNotNull(data);
    assertTrue(data instanceof String);
    ScriptParser p = new ScriptParser((String)data);
    assertEquals(2, p.getSize());
    assertEquals("UPDATE", SqlUtil.getSqlVerb(p.getCommand(0)));
    assertEquals("UPDATE", SqlUtil.getSqlVerb(p.getCommand(1)));
    assertTrue(p.getCommand(0).contains("id = 1"));
    assertTrue(p.getCommand(1).contains("id = 2"));
  }

  @Test
  public void testCopyAsJson()
    throws Exception
  {
    DataStore ds = createDataStore();
    int row = ds.addRow();
    ds.setValue(row, 0, 3);
    ds.setValue(row, 1, "Marvin \"the\" robot");
    ds.setValue(row, 2, null);

    final Clipboard testClip = new TestClipboard("testCopyAsJson");
    ClipBoardCopier copier = new ClipBoardCopier(ds)
    {
      @Override
      protected Clipboard getClipboard()
      {
        return testClip;
      }
    };

    String json = copier.createTextString(ExportType.JSON, false, false);
    String expected =
      "[\n" +
      "  {\"id\": 1, \"firstname\": \"Arthur\", \"lastname\": \"Dent\"},\n" +
      "  {\"id\": 2, \"firstname\": \"Ford\", \"lastname\": \"Prefect\"},\n" +
      "  {\"id\": 3, \"firstname\": \"Marvin \\\"the\\\" robot\", \"lastname\": null}\n" +
      "]";
    assertEquals(expected, json);
  }

  @Test
  public void testCopyAsMarkdown()
    throws Exception
  {
    DataStore ds = createDataStore();
    int row = ds.addRow();
    ds.setValue(row, 0, 3);
    ds.setValue(row, 1, "a|b");
    ds.setValue(row, 2, null);

    ClipBoardCopier copier = new ClipBoardCopier(ds);
    String md = copier.createTextString(ExportType.MARKDOWN, false, false);
    String[] lines = md.split("\n");
    assertEquals(5, lines.length);
    assertEquals("| id | firstname | lastname |", lines[0]);
    assertEquals("| ---: | :--- | :--- |", lines[1]);
    assertEquals("| 1 | Arthur | Dent |", lines[2]);
    assertEquals("| 2 | Ford | Prefect |", lines[3]);
    assertEquals("| 3 | a\\|b |  |", lines[4]);
  }

  @Test
  public void testCopyAsTextWithoutData()
    throws Exception
  {
    ColumnIdentifier id = new ColumnIdentifier("id", Types.INTEGER);
    DataStore ds = new DataStore(new ResultInfo(new ColumnIdentifier[] {id}));
    ClipBoardCopier copier = new ClipBoardCopier(ds);
    assertEquals(0, ds.getRowCount());
    assertNull(copier.createTextString(ExportType.JSON, false, false));
    assertNull(copier.createTextString(ExportType.MARKDOWN, false, false));
  }

  @Test
  public void testCopyAsTextUnsupportedType()
    throws Exception
  {
    ClipBoardCopier copier = new ClipBoardCopier(createDataStore());
    assertThrows(IllegalArgumentException.class, () -> copier.createTextString(ExportType.XML, false, false));
  }
}

