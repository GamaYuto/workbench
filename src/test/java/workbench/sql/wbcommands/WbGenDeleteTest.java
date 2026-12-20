/*
 * This file is part of SQL Workbench/J, https://www.sql-workbench.eu
 *
 * Copyright 2002-2026 Thomas Kellerer.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * You may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */
package workbench.sql.wbcommands;

import workbench.TestUtil;
import workbench.WbTestCase;

import workbench.db.ConnectionMgr;
import workbench.db.WbConnection;

import workbench.sql.StatementRunnerResult;
import workbench.sql.parser.ScriptParser;

import workbench.util.StringUtil;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class WbGenDeleteTest
  extends WbTestCase
{
  public WbGenDeleteTest()
  {
    super("GenerateDelete");
  }

  @AfterEach
  public void tearDown()
  {
    ConnectionMgr.getInstance().disconnectAll();
  }

  @Test
  public void testGenerateScript()
    throws Exception
  {
    WbConnection dbConnection = getTestUtil().getConnection();

    String ddl =
      """
      CREATE TABLE address
      (
         id           integer  NOT NULL,
         address_data varchar(100) not null,
         person_id    integer
      );
      ALTER TABLE address
         ADD CONSTRAINT address_pkey PRIMARY KEY (id);
      CREATE TABLE person
      (
         id        integer         NOT NULL,
         firstname varchar(50),
         lastname  varchar(50)
      );
      ALTER TABLE person
         ADD CONSTRAINT person_pkey PRIMARY KEY (id);

      ALTER TABLE address
        ADD CONSTRAINT fk_pers FOREIGN KEY (person_id)
        REFERENCES person (id);
      """;
    TestUtil.executeScript(dbConnection, ddl);


    WbGenDelete cmd = new WbGenDelete();
    cmd.setConnection(dbConnection);
    StatementRunnerResult result = cmd.execute(WbGenDelete.VERB + " -table=person -rootTableWhere='id = 42';");
    assertTrue(result.isSuccess());
    String script = result.getMessages().toString();
//    System.out.println(script);

    assertTrue(StringUtil.isNotBlank(script));
    ScriptParser parser = new ScriptParser(dbConnection);
    parser.setScript(script);
    assertEquals(2, parser.getSize());
    assertTrue(parser.getCommand(0).startsWith("DELETE FROM ADDRESS"));
    assertTrue(parser.getCommand(0).contains("WHERE (PERSON_ID IN ( SELECT ID FROM PERSON WHERE id=42))"));
    assertTrue(parser.getCommand(1).startsWith("DELETE FROM PERSON"));
    assertTrue(parser.getCommand(1).contains("WHERE id=42"));


    result = cmd.execute(WbGenDelete.VERB + " -table=person,address");
    assertTrue(result.isSuccess());
    script = result.getMessages().toString();
//    System.out.println(script);
    parser.setScript(script);
    assertEquals(2, parser.getSize());
    assertTrue(parser.getCommand(0).equals("DELETE FROM ADDRESS"));
    assertTrue(parser.getCommand(1).equals("DELETE FROM PERSON"));

    result = cmd.execute(WbGenDelete.VERB + " -table=person -columnValue='id:42';");
    String script2 = result.getMessages().toString();
//    System.out.println(script2);
    parser.setScript(script2);
    assertEquals(2, parser.getSize());
    assertTrue(parser.getCommand(0).startsWith("DELETE FROM ADDRESS"));
    assertTrue(parser.getCommand(0).contains("WHERE (PERSON_ID IN ( SELECT ID FROM PERSON WHERE id = 42))"));
    assertTrue(parser.getCommand(1).startsWith("DELETE FROM PERSON"));
    assertTrue(parser.getCommand(1).contains("WHERE id = 42"));
  }

}
