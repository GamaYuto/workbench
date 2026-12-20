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
package workbench.dbms.postgres;

import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;
import workbench.dbms.PostgresDbTest;

import workbench.db.DbObject;
import workbench.db.JdbcUtils;
import workbench.db.ObjectScripter;
import workbench.db.WbConnection;

import workbench.sql.parser.ParserType;
import workbench.sql.parser.ScriptParser;

import workbench.util.SqlUtil;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@PostgresDbTest
public class PgObjectScripterTest
  extends WbTestCase
{
  private static final String SCHEMA = "scripter_test";

  public PgObjectScripterTest()
  {
    super("PgObjectScripterTest");
  }

  @BeforeAll
  public static void setUpClass()
    throws Exception
  {
    PostgresTestUtil.initTestCase(SCHEMA);
  }

  @AfterAll
  public static void tearDownClass()
    throws Exception
  {
    PostgresTestUtil.cleanUpTestCase();
  }

  @Test
  public void testTableOptions()
    throws Exception
  {
    WbConnection con = PostgresTestUtil.getPostgresConnection();
    assertNotNull(con);

    TestUtil.executeScript(con,
      """
      create sequence code_seq;
      create table base_table (code varchar(10) default  'cd'|| to_char(nextval('code_seq'), '99999999'), some_data varchar(100));
      alter sequence code_seq owned by base_table.code;
      commit;
      """);

    List<DbObject> objects = con.getMetadata().getDbObjectList(null, null, SCHEMA, new String[] {"TABLE", "SEQUENCE" });
    ObjectScripter scripter = new ObjectScripter(objects, con);
    String script = scripter.getScript();
    ScriptParser parser = new ScriptParser(ParserType.Postgres);
    parser.setScript(script);
    System.out.println("****\n" + script);
    assertEquals(4, parser.getSize()); // three statements and a COMMIT
    if (JdbcUtils.hasMinimumServerVersion(con, "9.5"))
    {
      assertTrue(parser.getCommand(0).startsWith("CREATE SEQUENCE IF NOT EXISTS code_seq"));
    }
    else
    {
      assertTrue(parser.getCommand(0).startsWith("CREATE SEQUENCE code_seq"));
    }
    assertTrue(parser.getCommand(1).contains("nextval('code_seq'"));
    String seq = SqlUtil.makeCleanSql(parser.getCommand(2), true, false);
    assertTrue(seq.equals("ALTER SEQUENCE code_seq OWNED BY base_table.code"));
  }


}
