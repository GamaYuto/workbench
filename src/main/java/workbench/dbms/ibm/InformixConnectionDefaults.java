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

import java.util.Locale;
import java.util.Properties;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;
import workbench.resource.Settings;

/**
 * Default connection properties for the Informix JDBC driver.
 *
 * <p>The Informix driver uses a fetch buffer of only 4096 bytes (or the size of one row if that is larger)
 * for every network round trip, unless the environment variable {@code FET_BUF_SIZE} is set.
 * For queries returning many rows this results in a lot of round trips.</p>
 *
 * <p>If the connection profile does not define {@code FET_BUF_SIZE} (neither in the URL nor as a
 * connection property) a larger default is used. The value can be configured using the property
 * {@value #PROP_FETCH_BUFFER_SIZE}. A value of zero (or less) disables this.</p>
 *
 * @see <a href="https://help.hcl-software.com/hclinformix/15.0/jdbc/ids_jdbc_284.html">Manage the fetch buffer size</a>
 */
public class InformixConnectionDefaults
{
  public static final String FET_BUF_SIZE = "FET_BUF_SIZE";
  public static final String PROP_FETCH_BUFFER_SIZE = "workbench.db.informix_dynamic_server.fetchbuffer.size";
  public static final int DEFAULT_FETCH_BUFFER_SIZE = 65536;

  private InformixConnectionDefaults()
  {
  }

  public static boolean isInformixUrl(String url)
  {
    if (url == null) return false;
    return url.toLowerCase(Locale.ROOT).startsWith("jdbc:informix-sqli:");
  }

  public static int getConfiguredFetchBufferSize()
  {
    return Settings.getInstance().getIntProperty(PROP_FETCH_BUFFER_SIZE, DEFAULT_FETCH_BUFFER_SIZE);
  }

  /**
   * Adds the configured default fetch buffer size to the connection properties
   * if this is an Informix connection and the user did not define one.
   *
   * @param url    the JDBC URL used to connect
   * @param props  the connection properties passed to the driver
   */
  public static void applyDefaults(String url, Properties props)
  {
    if (!isInformixUrl(url)) return;
    int size = getConfiguredFetchBufferSize();
    if (applyFetchBufferSize(url, props, size))
    {
      LogMgr.logInfo(new CallerInfo(){}, "Using " + FET_BUF_SIZE + "=" + size + " for Informix connection");
    }
  }

  /**
   * Sets {@code FET_BUF_SIZE} to the given size, unless it is already defined
   * in the URL or in the properties (the check is case-insensitive).
   *
   * @return true if the property was added
   */
  static boolean applyFetchBufferSize(String url, Properties props, int size)
  {
    if (size <= 0 || props == null || !isInformixUrl(url)) return false;
    if (isDefinedInUrl(url) || isDefinedInProperties(props)) return false;
    props.setProperty(FET_BUF_SIZE, Integer.toString(size));
    return true;
  }

  private static boolean isDefinedInUrl(String url)
  {
    return url.toUpperCase(Locale.ROOT).contains(FET_BUF_SIZE + "=");
  }

  private static boolean isDefinedInProperties(Properties props)
  {
    for (String key : props.stringPropertyNames())
    {
      if (FET_BUF_SIZE.equalsIgnoreCase(key.trim())) return true;
    }
    return false;
  }
}
