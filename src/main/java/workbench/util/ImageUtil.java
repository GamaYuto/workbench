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

import java.awt.Image;
import java.awt.MediaTracker;
import java.awt.Toolkit;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.sql.Blob;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.swing.JPanel;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;
import workbench.resource.Settings;


public class ImageUtil
{
  private static final JPanel DUMMY_PANEL = new JPanel();

  public enum GifType
  {
    Standard,
    Animated,
    None;
  }

  public static Image createImage(Object image)
  {
    if (image instanceof byte[] ba)
    {
      return createImage(ba);
    }
    else if (image instanceof Blob blob)
    {
      return createImage(blob);
    }
    else if (image instanceof File f)
    {
      return createImage(f);
    }
    return null;
  }

  private static Image createImage(File imageData)
  {
    try (InputStream in = new BufferedInputStream(new FileInputStream(imageData));)
    {
      return createImage(in.readAllBytes());
    }
    catch (Exception ex)
    {
      return null;
    }
  }

  private static Image createImage(Blob imageData)
  {
    if (imageData == null) return null;
    try
    {
      byte[] data = imageData.getBytes(1, (int)imageData.length());
      return createImage(data);
    }
    catch (SQLException ex)
    {
      return null;
    }
  }

  private static Image createImage(byte[] imageData)
  {
    if (imageData == null) return null;
    if (imageData.length < 4) return null;

    Image img = Toolkit.getDefaultToolkit().createImage(imageData);
    MediaTracker tracker = new MediaTracker(DUMMY_PANEL);
    try
    {
      // this is necessary in order to get the correct size information of the image
      tracker.addImage(img, 0);
      tracker.waitForID(0);
    }
    catch (InterruptedException ex)
    {
    }
    return img;
  }

  public static boolean isPng(File image)
  {
    return MimeTypeHeader.PNG.isHeaderFor(image);
  }

  public static boolean isGifIcon(File file)
  {
    return getGifType(file) == GifType.Standard;
  }

  /**
   * Returns the type of an GIF image.
   *
   * Taken from: https://forums.oracle.com/thread/1270979
   *
   * @param file  the file to check
   * @return the type of the GIF image
   */
  public static GifType getGifType(File file)
  {
    byte[] version = new byte[3];
    InputStream in = null;
    GifType result = GifType.None;

    try
    {
      in = new BufferedInputStream(new FileInputStream(file));

      // Read the GIF header and check if the file is a GIF file
      in.read(version, 0, 3);

      byte[] gif = new byte[] { 0x47, 0x49, 0x46 }; // "GIF"

      if (Arrays.equals(version, gif))
      {
        result = GifType.Standard;

        int numberOfExtension = 0;
        boolean extensionIntro = false;

        int value = in.read();

        // Read until the EOF or if extensions are > 2
        // We try to detect the Graphic Control Extension, beginning with 0x21 0xF9
        while (value != -1 && numberOfExtension < 2)
        {
          if (value == 0x21)
          {
            extensionIntro = true;
          }
          else if (value == 0xF9 && extensionIntro)
          {
            numberOfExtension++;
            extensionIntro = false;
          }
          else
          {
            extensionIntro = false;
          }
          value = in.read();
        }

        if (numberOfExtension > 1)
        {
          result = GifType.Animated;
        }
      }
    }
    catch (Throwable th)
    {
      result = GifType.None;
    }
    finally
    {
      FileUtil.closeQuietely(in);
    }
    return result;
  }

  /**
   * Extracts the filenames from the given (path-like) list of files and checks
   * if they reference valid (usable) icon files.
   *
   * @see #isPng(java.io.File)
   * @see #isGifIcon(java.io.File)
   *
   * @return a list of valid icon files, never null
   *
   */
  public static List<File> getIcons(String iconList)
  {
    List<File> iconFiles = new ArrayList<>(2);
    if (StringUtil.isBlank(iconList)) return iconFiles;

    ClasspathUtil cpUtil = new ClasspathUtil();
    try
    {
      List<String> fileNames = StringUtil.stringToList(iconList, System.getProperty("path.separator"));
      File jarDir = cpUtil.getJarFile().getParentFile();
      File confDir = Settings.getInstance().getConfigDir();

      for (String fname : fileNames)
      {
        if (StringUtil.isNotEmpty(fname))
        {
          File f = new File(fname);
          if (!f.isAbsolute())
          {
            f = new File(jarDir, fname);
            if (!f.exists())
            {
              f = new File(confDir, fname);
            }
          }
          if (ImageUtil.isPng(f) || ImageUtil.isGifIcon(f))
          {
            iconFiles.add(f);
          }
          else
          {
            LogMgr.logWarning(new CallerInfo(){}, "Ignoring invalid icon file: " + f.getAbsolutePath());
          }
        }
      }
    }
    catch (Throwable e)
    {
      LogMgr.logError(new CallerInfo(){}, "Could not retrieve list of icon files", e);
      iconFiles.clear();
    }
    return iconFiles;
  }

}
