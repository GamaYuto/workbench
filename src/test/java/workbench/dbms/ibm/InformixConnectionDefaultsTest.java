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
package workbench.dbms.ibm;

import java.util.Properties;

import workbench.WbTestCase;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class InformixConnectionDefaultsTest
  extends WbTestCase
{
  private static final String URL = "jdbc:informix-sqli://dbhost:9088/stores:INFORMIXSERVER=ol_informix";

  public InformixConnectionDefaultsTest()
  {
    super("InformixConnectionDefaultsTest");
  }

  @Test
  public void testAddsDefault()
  {
    Properties props = new Properties();
    assertTrue(InformixConnectionDefaults.applyFetchBufferSize(URL, props, 65536));
    assertEquals("65536", props.getProperty("FET_BUF_SIZE"));
  }

  @Test
  public void testUrlIsCaseInsensitive()
  {
    Properties props = new Properties();
    assertTrue(InformixConnectionDefaults.applyFetchBufferSize("jdbc:Informix-sqli://cleo:1550/db:INFORMIXSERVER=x", props, 32768));
    assertEquals("32768", props.getProperty("FET_BUF_SIZE"));
  }

  @Test
  public void testOtherDatabasesUnchanged()
  {
    Properties props = new Properties();
    assertFalse(InformixConnectionDefaults.applyFetchBufferSize("jdbc:postgresql://localhost/test", props, 65536));
    assertFalse(InformixConnectionDefaults.applyFetchBufferSize(null, props, 65536));
    assertTrue(props.isEmpty());
  }

  @Test
  public void testKeepsUserProperty()
  {
    Properties props = new Properties();
    props.setProperty("fet_buf_size", "8192");
    assertFalse(InformixConnectionDefaults.applyFetchBufferSize(URL, props, 65536));
    assertEquals("8192", props.getProperty("fet_buf_size"));
    assertNull(props.getProperty("FET_BUF_SIZE"));
  }

  @Test
  public void testKeepsProfileDefaults()
  {
    // ConnectionMgr passes the profile's properties as defaults of a new Properties instance
    Properties profileProps = new Properties();
    profileProps.setProperty("FET_BUF_SIZE", "16384");
    Properties props = new Properties(profileProps);
    assertFalse(InformixConnectionDefaults.applyFetchBufferSize(URL, props, 65536));
    assertEquals("16384", props.getProperty("FET_BUF_SIZE"));
  }

  @Test
  public void testKeepsUrlValue()
  {
    Properties props = new Properties();
    assertFalse(InformixConnectionDefaults.applyFetchBufferSize(URL + ";FET_BUF_SIZE=4096", props, 65536));
    assertTrue(props.isEmpty());
  }

  @Test
  public void testDisabled()
  {
    Properties props = new Properties();
    assertFalse(InformixConnectionDefaults.applyFetchBufferSize(URL, props, 0));
    assertFalse(InformixConnectionDefaults.applyFetchBufferSize(URL, props, -1));
    assertTrue(props.isEmpty());
  }

  @Test
  public void testConfiguredDefault()
  {
    assertEquals(InformixConnectionDefaults.DEFAULT_FETCH_BUFFER_SIZE, InformixConnectionDefaults.getConfiguredFetchBufferSize());
  }
}
