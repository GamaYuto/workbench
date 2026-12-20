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

import java.io.File;
import java.sql.Blob;

public enum MimeTypeHeader
{
  // based on https://en.wikipedia.org/wiki/List_of_file_signatures
  JPG("image/jpeg", new byte[]{(byte)0xFF, (byte)0xD8, (byte)0xFF}),
  PNG("image/png", new byte[]{(byte)0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a}),
  JPG2000("image/jpeg", new byte[]{0x00, 0x00, 0x00, 0x0C, 0x50}),
  BMP("image/bmp", new byte[]{0x42, 0x4D}),
  GIF("image/gif", new byte[]{'G', 'I', 'F', '8'}),
  TIFF_LE("image/tiff", new byte[]{0x49, 0x49, 0x2a, 0x00}),
  TIFF_BE("image/tiff", new byte[]{0x4d, 0x4d, 0x00, 0x2a}),
  WEBP("image/webp", new byte[]{0x52,0x49, 0x46, 0x46}),

  PDF("application/pdf", new byte[]{'%', 'P', 'D', 'F', '-'}, false);

  private final byte[] header;
  private final String name;
  private final boolean isImage;

  private MimeTypeHeader(String name, byte[] header)
  {
    this(name, header, true);
  }

  private MimeTypeHeader(String name, byte[] header, boolean isImage)
  {
    this.name = name;
    this.header = header;
    this.isImage = isImage;
  }

  public String getName()
  {
    return name;
  }

  public boolean isImage()
  {
    return isImage;
  }

  public static boolean isImage(Object value)
  {
    if (value == null) return false;
    if (value instanceof byte[] ba)
    {
      return isImage(ba);
    }

    if (value instanceof Blob blob)
    {
      try
      {
        return isImage(blob.getBytes(0, getMaxHeaderLength() + 1));
      }
      catch (Exception ex)
      {
        return false;
      }
    }

    if (value instanceof File f)
    {
      try
      {
        byte[] data = FileUtil.readBytes(f, getMaxHeaderLength() + 1);
        return isImage(data);
      }
      catch (Exception ex)
      {
        return false;
      }
    }

    return false;
  }

  public static boolean isImage(byte[] input)
  {
    for (MimeTypeHeader mime : values())
    {
      if (mime.isImage() && mime.isHeaderFor(input)) return true;
    }
    return true;
  }

  private static int getMaxHeaderLength()
  {
    int maxHeaderLength = 0;
    for (MimeTypeHeader mime : values())
    {
      if (mime.isImage() && mime.header.length > maxHeaderLength)
      {
        maxHeaderLength = mime.header.length;
      }
    }
    return maxHeaderLength;
  }

  public boolean isHeaderFor(File input)
  {
    if (input == null || !input.exists()) return false;
    try
    {
      byte[] data = FileUtil.readBytes(input, getMaxHeaderLength()+1);
      return isHeaderFor(data);
    }
    catch (Exception ex)
    {
      return false;
    }
  }

  public boolean isHeaderFor(byte[] input)
  {
    if (header == null || input == null || header.length == 0 || input.length == 0) return false;
    if (input.length < header.length) return false;
    for (int i=0; i < header.length; i++)
    {
      if (header[i] != input[i]) return false;
    }
    return true;
  }

}
