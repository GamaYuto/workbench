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

import java.sql.Types;

import workbench.WbTestCase;

import workbench.db.ColumnIdentifier;

import workbench.storage.ResultInfo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ImportStringVerifierTest
  extends WbTestCase
{

  public ImportStringVerifierTest()
  {
    super();
    prepare();
  }

  @Test
  public void testCheckData()
  {
    String data = "id\tfirstname\tlastname\n1\tArthur\tDent";
    ColumnIdentifier id = new ColumnIdentifier("ID", Types.INTEGER);
    ColumnIdentifier fname = new ColumnIdentifier("FIRSTNAME", Types.VARCHAR);
    ColumnIdentifier lname = new ColumnIdentifier("LASTNAME", Types.VARCHAR);
    ResultInfo info = new ResultInfo(new ColumnIdentifier[]
      {
        id, lname, fname
      });
    ImportStringVerifier v = new ImportStringVerifier(data, info);
    assertTrue(v.checkData());

    data = "1\tArthur\tDent";
    v = new ImportStringVerifier(data, info);
    // If the number of columns matches, it is assumed the data is "OK"
    assertTrue(v.checkData());

    data = "Arthur\tDent";
    v = new ImportStringVerifier(data, info);
    assertFalse(v.checkData());

  }
}
