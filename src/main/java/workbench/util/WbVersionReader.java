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
package workbench.util;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.InputStream;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import javax.swing.Timer;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;
import workbench.resource.ForkInfo;
import workbench.resource.ResourceMgr;

/**
 *
 * 
 */
public class WbVersionReader
  implements ActionListener
{
  private VersionNumber currentDevBuildNumber;
  private String currentDevBuildDate;
  private VersionNumber currentStableBuildNumber;
  private String currentStableBuildDate;
  private final String userAgent;
  private boolean success = false;
  private Timer timeout;
  private ActionListener client;
  private Thread readThread;
  private String downloadUrl;
  private long downloadSize;
  private String downloadSha256;

  /**
   * Constructor only for unit testing
   */
  WbVersionReader(VersionNumber dev, VersionNumber stable)
  {
    this.currentDevBuildNumber = dev;
    this.currentStableBuildNumber = stable;
    this.userAgent = "VersionTest";
  }

  public WbVersionReader(ActionListener a)
  {
    this("manual", a);
  }

  public WbVersionReader(String type, ActionListener a)
  {
    // GitHub requires a User-Agent, nothing about the user or the system is sent
    this.userAgent = "SQLWorkbench-J-UpdateCheck/" + (ForkInfo.hasVersion() ? ForkInfo.getVersion() : "dev");
    this.client = a;
  }

  public void startCheckThread()
  {
    this.timeout = new Timer(60 * 1000, this);
    this.timeout.start();

    this.readThread = WbThread.startVirtualThread("VersionReaderThread", this::readBuildInfo);
  }

  public boolean success()
  {
    return success;
  }

  private void readBuildInfo()
  {
    long start = System.currentTimeMillis();
    InputStream in = null;
    try
    {
      // The latest version of this build is published as a GitHub release
      // (the address can only be replaced with a system property, which is used by the tests)
      URL url = new URL(System.getProperty(UpdateInstaller.PROP_API_URL, ForkInfo.LATEST_RELEASE_API));

      URLConnection conn = url.openConnection();
      conn.setRequestProperty("User-Agent", this.userAgent);
      conn.setRequestProperty("Accept", "application/vnd.github+json");

      in = conn.getInputStream();
      String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
      parseLatestRelease(json);
      success = this.currentStableBuildNumber != null && this.currentStableBuildNumber.isValid();

      long end = System.currentTimeMillis();
      LogMgr.logDebug(new CallerInfo(){}, "Retrieving version information took " + (end - start) + "ms");
    }
    catch (Exception e)
    {
      LogMgr.logWarning(new CallerInfo(){},"Could not read version information", e);
      success = false;
    }
    finally
    {
      FileUtil.closeQuietely(in);
      if (timeout != null)
      {
        timeout.stop();
        timeout = null;
      }
      if (client != null)
      {
        ActionEvent e = new ActionEvent(WbVersionReader.this, 1, success ? "versionChecked" : "error");
        client.actionPerformed(e);
      }
    }
  }

  public UpdateVersion getAvailableUpdate()
  {
    if (ForkInfo.hasVersion())
    {
      return getAvailableUpdate(ForkInfo.getVersionNumber());
    }
    return getAvailableUpdate(ResourceMgr.getBuildNumber());
  }

  /**
   * Reads the version (tag_name, e.g. "v1.2.2") and the date (published_at) from the
   * JSON returned by the GitHub API for the latest release.
   */
  void parseLatestRelease(String json)
  {
    this.currentDevBuildNumber = null;
    this.currentDevBuildDate = null;
    this.currentStableBuildNumber = null;
    this.currentStableBuildDate = null;

    Object doc = SimpleJsonParser.parse(json);
    if (!(doc instanceof Map<?, ?> release)) return;

    Object tag = release.get("tag_name");
    if (tag != null)
    {
      this.currentStableBuildNumber = new VersionNumber(tag.toString());
    }
    Object published = release.get("published_at");
    if (published != null)
    {
      String date = published.toString();
      this.currentStableBuildDate = date.length() >= 10 ? date.substring(0, 10) : date;
    }
    parseDownload(release.get("assets"));
  }

  /**
   * Looks for the package (sqlworkbench-X.Y.Z.zip) in the files of the release.
   */
  private void parseDownload(Object assets)
  {
    this.downloadUrl = null;
    this.downloadSize = -1;
    this.downloadSha256 = null;
    if (!(assets instanceof List<?> list)) return;

    for (Object item : list)
    {
      if (!(item instanceof Map<?, ?> asset)) continue;
      Object name = asset.get("name");
      Object url = asset.get("browser_download_url");
      if (name == null || url == null) continue;
      if (!name.toString().toLowerCase().matches("sqlworkbench.*\\.zip")) continue;

      this.downloadUrl = url.toString();
      Object size = asset.get("size");
      this.downloadSize = (size instanceof Number n) ? n.longValue() : -1;
      Object digest = asset.get("digest");
      if (digest != null && digest.toString().toLowerCase().startsWith("sha256:"))
      {
        this.downloadSha256 = digest.toString().substring("sha256:".length()).trim().toLowerCase();
      }
      return;
    }
  }

  /**
   * The address of the package of the latest release (a zip file), or null if the release does not have one.
   */
  public String getDownloadUrl()
  {
    return downloadUrl;
  }

  /**
   * The size of the package in bytes, -1 if unknown.
   */
  public long getDownloadSize()
  {
    return downloadSize;
  }

  /**
   * The SHA-256 checksum of the package (hex), or null if GitHub did not report one.
   */
  public String getDownloadSha256()
  {
    return downloadSha256;
  }

  public UpdateVersion getAvailableUpdate(VersionNumber current)
  {
    if (UpdateCheck.DEBUG) return UpdateVersion.stable;
    if (currentDevBuildNumber != null && currentDevBuildNumber.isNewerThan(current)) return UpdateVersion.devBuild;
    if (currentStableBuildNumber != null && currentStableBuildNumber.isNewerThan(current)) return UpdateVersion.stable;
    return UpdateVersion.none;
  }

  public VersionNumber getDevBuildNumber()
  {
    return this.currentDevBuildNumber;
  }

  public String getDevBuildDate()
  {
    return this.currentDevBuildDate;
  }

  public VersionNumber getStableBuildNumber()
  {
    return this.currentStableBuildNumber;
  }

  public String getStableBuildDate()
  {
    return this.currentStableBuildDate;
  }

  @Override
  public void actionPerformed(ActionEvent e)
  {
    if (e.getSource() == this.timeout)
    {
      if (this.readThread != null)
      {
        this.readThread.interrupt();
      }
      this.success = false;
    }
  }
}
