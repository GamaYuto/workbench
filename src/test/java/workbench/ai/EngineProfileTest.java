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
package workbench.ai;

import workbench.WbTestCase;

import workbench.db.ConnectionMgr;
import workbench.db.DBID;
import workbench.db.WbConnection;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class EngineProfileTest
  extends WbTestCase
{
  public EngineProfileTest()
  {
    super("EngineProfileTest");
  }

  @AfterEach
  public void tearDown()
    throws Exception
  {
    ConnectionMgr.getInstance().disconnectAll();
  }

  @Test
  public void testPostgres()
  {
    EngineProfile profile = new EngineProfile(DBID.Postgres.getId(), "PostgreSQL", "16.2", "LIMIT %max_rows%");
    assertTrue(profile.isKnownDialect());
    String text = profile.toPromptText();
    assertTrue(text.contains("PostgreSQL, version 16.2"));
    assertTrue(text.contains("ILIKE"));
    assertTrue(text.contains("add this at the end of the query: LIMIT 10"));
  }

  @Test
  public void testInformix()
  {
    EngineProfile profile = new EngineProfile(DBID.Informix.getId(), "Informix Dynamic Server", "12.10.FC10", "FIRST %max_rows%");
    assertTrue(profile.isKnownDialect());
    String text = profile.toPromptText();
    assertTrue(text.contains("SELECT FIRST n"));
    assertTrue(text.contains("SELECT FIRST 10 column_list FROM"), text);
    assertTrue(text.contains("right after SELECT"));
    assertTrue(text.contains("DELIMIDENT"));
    assertTrue(text.contains("There is no ILIKE"));
    assertFalse(text.contains("LIMIT 10"));
  }

  @Test
  public void testSqlServer()
  {
    EngineProfile profile = new EngineProfile(DBID.SQL_Server.getId(), "Microsoft SQL Server", "16.00", "TOP (%max_rows%)");
    String description = profile.getLimitDescription();
    assertNotNull(description);
    assertTrue(description.contains("SELECT TOP (10)"));
  }

  @Test
  public void testOldOracleHasNoLimitClause()
  {
    EngineProfile profile = new EngineProfile(DBID.Oracle.getId(), "Oracle", "11.2.0.4.0", null);
    assertNull(profile.getLimitDescription());
    assertTrue(profile.toPromptText().contains("ROWNUM"));
  }

  @Test
  public void testUnknownEngine()
  {
    EngineProfile profile = new EngineProfile("some_unknown_db", null, null, null);
    assertFalse(profile.isKnownDialect());
    assertEquals("unknown", profile.getProductName());
    String text = profile.toPromptText();
    assertTrue(text.contains("portable standard SQL"));
    assertNull(profile.getLimitDescription());
  }

  @Test
  public void testVersionIsCleaned()
  {
    EngineProfile multiLine = new EngineProfile(DBID.Postgres.getId(), "PostgreSQL", "16.2\nsecond line", null);
    assertEquals("16.2", multiLine.getVersion());

    String longVersion = "1".repeat(500);
    EngineProfile longer = new EngineProfile(DBID.Postgres.getId(), "PostgreSQL", longVersion, null);
    assertEquals(80, longer.getVersion().length());

    EngineProfile none = new EngineProfile(DBID.Postgres.getId(), "PostgreSQL", "  ", null);
    assertEquals("", none.getVersion());
    assertFalse(none.toPromptText().contains("version"));
  }

  @Test
  public void testLimitWithoutPlaceholderIsIgnored()
  {
    EngineProfile profile = new EngineProfile(DBID.Postgres.getId(), "PostgreSQL", "16", "LIMIT");
    assertNull(profile.getLimitDescription());
  }

  @Test
  public void testEveryListedDialectHasNotes()
  {
    for (DBID id : new DBID[] { DBID.Postgres, DBID.Informix, DBID.Oracle, DBID.SQL_Server, DBID.MySQL, DBID.MariaDB,
                                DBID.H2, DBID.HSQLDB, DBID.Derby, DBID.DB2_LUW, DBID.Firebird, DBID.SQLite })
    {
      assertFalse(DialectNotes.getNotes(id).isEmpty(), "no notes for " + id);
    }
    assertTrue(DialectNotes.getNotes(DBID.Unknown).isEmpty());
    assertTrue(DialectNotes.getNotes(null).isEmpty());
  }

  @Test
  public void testFromConnection()
    throws Exception
  {
    WbConnection con = getTestUtil().getConnection();
    EngineProfile profile = EngineProfile.forConnection(con);
    assertEquals(DBID.H2.getId(), profile.getDbId());
    assertTrue(profile.getProductName().toLowerCase().contains("h2"));
    assertTrue(profile.isKnownDialect());
    String limit = profile.getLimitDescription();
    assertNotNull(limit);
    assertTrue(limit.contains("LIMIT 10"));
  }
}
