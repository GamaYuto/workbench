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
package workbench.resource;

import java.io.InputStream;
import java.util.Properties;

import workbench.util.StringUtil;
import workbench.util.VersionNumber;

/**
 * Version and project information of this modified build of SQL Workbench/J.
 *
 * <p>The version is read from <tt>workbench/resource/fork.properties</tt>. Updates are
 * published as GitHub releases of {@link #REPOSITORY}.</p>
 *
 * <p>The original build number ({@link ResourceMgr#getBuildNumber()}) is not changed,
 * because it is also used to migrate the settings.</p>
 */
public final class ForkInfo
{
  public static final String REPOSITORY = "JNACHO2001/workbench";
  public static final String REPOSITORY_URL = "https://github.com/" + REPOSITORY;
  public static final String RELEASES_URL = REPOSITORY_URL + "/releases/latest";
  public static final String ISSUES_URL = REPOSITORY_URL + "/issues";
  public static final String LATEST_RELEASE_API = "https://api.github.com/repos/" + REPOSITORY + "/releases/latest";

  private static final Properties PROPS = load();

  private ForkInfo()
  {
  }

  private static Properties load()
  {
    Properties props = new Properties();
    try (InputStream in = ForkInfo.class.getResourceAsStream("fork.properties"))
    {
      if (in != null)
      {
        props.load(in);
      }
    }
    catch (Throwable th)
    {
      // ignore, the version is simply not available
    }
    return props;
  }

  /**
   * The version of this build, e.g. "1.2.2". Empty if not available.
   */
  public static String getVersion()
  {
    return StringUtil.trimToEmpty(PROPS.getProperty("version"));
  }

  public static String getReleaseDate()
  {
    return StringUtil.trimToEmpty(PROPS.getProperty("date"));
  }

  public static boolean hasVersion()
  {
    return StringUtil.isNotBlank(getVersion());
  }

  public static VersionNumber getVersionNumber()
  {
    return new VersionNumber(getVersion());
  }

  /**
   * Formats a version and a date for display, e.g. "Version 1.2.2 (2026-12-21)".
   */
  public static String formatVersion(Object version, String date)
  {
    if (StringUtil.isBlank(date))
    {
      return ResourceMgr.getFormattedString("TxtForkVersionShort", version);
    }
    return ResourceMgr.getFormattedString("TxtForkVersion", version, date);
  }
}
