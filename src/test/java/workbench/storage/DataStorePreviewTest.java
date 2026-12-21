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

import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;

import workbench.db.ConnectionMgr;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class DataStorePreviewTest
  extends WbTestCase
{
  public DataStorePreviewTest()
  {
    super("DataStorePreviewTest");
  }

  @AfterEach
  public void tearDown()
  {
    ConnectionMgr.getInstance().disconnectAll();
  }

  private WbConnection createData(int rows)
    throws Exception
  {
    TestUtil util = getTestUtil();
    util.emptyBaseDirectory();
    WbConnection con = util.getConnection();
    TestUtil.executeScript(con,
      "create table preview_test (id integer, name varchar(20));\n" +
      "insert into preview_test select x, 'name ' || x from system_range(1, " + rows + ");\n" +
      "commit;");
    return con;
  }

  private DataStore load(WbConnection con, int maxRows, int previewRows, List<DataStore> previews)
    throws Exception
  {
    String sql = "select id, name from preview_test order by id";
    try (Statement stmt = con.createStatement();
         ResultSet rs = stmt.executeQuery(sql))
    {
      DataStore ds = new DataStore(rs, false, null, maxRows, con);
      ds.setGeneratingSql(sql);
      ds.setPreviewListener(previews::add, previewRows);
      ds.initData(rs, maxRows);
      return ds;
    }
  }

  @Test
  public void testPreview()
    throws Exception
  {
    WbConnection con = createData(25);
    List<DataStore> previews = new ArrayList<>();
    DataStore ds = load(con, 0, 10, previews);

    assertEquals(25, ds.getRowCount());
    assertEquals(1, previews.size());

    DataStore preview = previews.get(0);
    assertEquals(10, preview.getRowCount());
    assertEquals(2, preview.getColumnCount());
    assertEquals(1, ((Number)preview.getValue(0, 0)).intValue());
    assertEquals("name 10", preview.getValueAsString(9, 1));
    assertEquals(ds.getGeneratingSql(), preview.getGeneratingSql());
    assertFalse(preview.isModified());

    // the preview is a copy, changing it must not change the real result
    preview.setValue(0, 1, "changed");
    assertEquals("name 1", ds.getValueAsString(0, 1));
  }

  @Test
  public void testNoPreviewForSmallResult()
    throws Exception
  {
    WbConnection con = createData(5);
    List<DataStore> previews = new ArrayList<>();
    DataStore ds = load(con, 0, 10, previews);
    assertEquals(5, ds.getRowCount());
    assertTrue(previews.isEmpty());
  }

  @Test
  public void testNoPreviewAtRowLimit()
    throws Exception
  {
    WbConnection con = createData(25);
    List<DataStore> previews = new ArrayList<>();
    load(con, 10, 10, previews);
    assertTrue(previews.isEmpty());
  }

  @Test
  public void testDisabled()
    throws Exception
  {
    WbConnection con = createData(25);
    List<DataStore> previews = new ArrayList<>();
    load(con, 0, 0, previews);
    assertTrue(previews.isEmpty());
  }
}
