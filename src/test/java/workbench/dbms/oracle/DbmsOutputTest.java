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
package workbench.dbms.oracle;

import java.sql.Statement;

import workbench.WbTestCase;
import workbench.dbms.OracleDbTest;

import workbench.db.JdbcUtils;
import workbench.db.WbConnection;

import workbench.util.StringUtil;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@OracleDbTest
public class DbmsOutputTest
  extends WbTestCase
{
  public DbmsOutputTest()
  {
    super("DbmsOutputTest");
  }

  @AfterEach
  public void tearDown()
    throws Exception
  {
    OracleTestUtil.cleanUpTestCase();
  }

  @Test
  public void testOutput()
    throws Exception
  {
    WbConnection con = OracleTestUtil.getOracleConnection();
    assertNotNull(con);

    Statement stmt = null;
    try
    {
      stmt = con.createStatement();
      DbmsOutput output = new DbmsOutput(con.getSqlConnection());
      output.enable(-1);
      stmt.execute("begin\n dbms_output.put_line('Hello, World'); end;");
      String out = output.getResult();
      assertEquals("Hello, World", out.trim());

      stmt.execute(
        """
        begin
           dbms_output.put_line('Line 1 with some text');
           dbms_output.put_line('');
           dbms_output.put_line('And line two with some more text');
         end;""");
      out = output.getResult();
      assertEquals("Line 1 with some text\n\nAnd line two with some more text", out.trim());

      output.disable();
      stmt.execute("begin\n dbms_output.put_line('Hello, World'); end;");
      out = output.getResult();
      assertTrue(StringUtil.isEmpty(out));

      output.close();
    }
    finally
    {
      JdbcUtils.closeStatement(stmt);
    }
  }
}
