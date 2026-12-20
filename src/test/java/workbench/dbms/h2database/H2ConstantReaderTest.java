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
package workbench.dbms.h2database;

import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;

import workbench.db.ConnectionMgr;
import workbench.db.DbObject;
import workbench.db.TableIdentifier;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class H2ConstantReaderTest
  extends WbTestCase
{

  public H2ConstantReaderTest()
  {
    super("H2ConstantReaderTest");
  }

  @AfterAll
  public static void tearDown()
  {
    ConnectionMgr.getInstance().disconnectAll();
  }

  @Test
  public void testGetConstantsList()
    throws Exception
  {
    TestUtil util = getTestUtil();
    WbConnection con = util.getConnection();

    String script = "CREATE CONSTANT THE_ANSWER VALUE 42;";
    TestUtil.executeScript(con, script);

    List<TableIdentifier> objects = con.getMetadata().getObjectList(null, new String[] { "CONSTANT" });
    assertNotNull(objects);
    assertEquals(1, objects.size());

    DbObject dbo = con.getMetadata().getObjectDefinition(objects.get(0));
    assertTrue(dbo instanceof H2Constant);
    H2Constant constant = (H2Constant)dbo;
    assertEquals("THE_ANSWER", constant.getObjectName());
    assertEquals("INTEGER", constant.getDataType());
    assertEquals("42", constant.getValue());
  }

}
