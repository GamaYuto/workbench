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
package workbench.sql.wbcommands.console;

import java.util.List;
import java.util.Properties;

import workbench.WbTestCase;

import workbench.db.ConnectionMgr;
import workbench.db.ConnectionProfile;

import workbench.sql.StatementRunnerResult;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class WbCreateProfileTest
  extends WbTestCase
{

  public WbCreateProfileTest()
  {
    super("WbCreateProfileTest");
  }

  @BeforeEach
  public void setUp()
  {
    ConnectionMgr.getInstance().clearProfiles();
  }

  @AfterEach
  public void tearDown()
  {
    ConnectionMgr.getInstance().clearProfiles();
  }

  @Test
  public void testExecute()
    throws Exception
  {
    WbCreateProfile create = new WbCreateProfile();

    String cmd =
      """
      wbcreateprofile    -name=newprofile
         -profilegroup=postgres
         -url='jdbc:postgresql://localhost/wbtest'
         -username=thomas
         -password=welcome
         -connectionProperties='foo=bar'
         -driverClass=org.postgresql.Driver
      """;

    StatementRunnerResult result = create.execute(cmd);
    assertTrue(result.isSuccess());

    List<ConnectionProfile> profiles = ConnectionMgr.getInstance().getProfiles();
    assertEquals(1, profiles.size());
    ConnectionProfile p = profiles.get(0);
    assertEquals("newprofile", p.getName());
    assertEquals("postgres", p.getLastGroupName());
    assertEquals("thomas", p.getUsername());
    Properties props = p.getConnectionProperties();
    assertNotNull(props);
    assertEquals("bar", props.getProperty("foo"));
  }

}
