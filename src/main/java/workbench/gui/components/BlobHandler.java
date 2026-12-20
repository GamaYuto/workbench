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
package workbench.gui.components;

import java.awt.Dialog;
import java.awt.Frame;
import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Reader;
import java.io.UnsupportedEncodingException;
import java.sql.Blob;
import java.sql.SQLException;

import workbench.WbManager;
import workbench.log.CallerInfo;
import workbench.log.LogMgr;
import workbench.resource.ResourceMgr;
import workbench.resource.Settings;

import workbench.gui.WbSwingUtilities;
import workbench.gui.dialogs.BlobInfoDialog;
import workbench.gui.dialogs.ImageViewer;

import workbench.util.EncodingUtil;
import workbench.util.FileUtil;
import workbench.util.StringUtil;

public class BlobHandler
{
  private File uploadFile;
  private byte[] newValue;

  private boolean setToNull = false;

  public StringBuilder getByteDisplay(Object value)
  {
    long l = getBlobSize(value);
    return getByteDisplay(l);
  }

  public boolean setToNull()
  {
    return this.setToNull;
  }

  public Object getValueToUse()
  {
    if (this.setToNull) return null;
    if (this.uploadFile != null) return uploadFile;
    return newValue;
  }

  public File getUploadFile()
  {
    return uploadFile;
  }

  public StringBuilder getByteDisplay(long l)
  {
    StringBuilder result = new StringBuilder(32);

    if (l < 1024)
    {
      result.append(Long.toString(l));
      result.append(' ');
    }
    else if (l < 1024*1024)
    {
      result.append(Long.toString(l/1024));
      result.append(" K");
    }
    else
    {
      result.append(Long.toString(l/(1024*1024)));
      result.append(" M");
    }
    result.append('B');
    return result;
  }

  public byte[] getBlobAsArray(Object value)
  {
    if (value == null)
    {
      return null;
    }

    if (value instanceof Blob blob)
    {
      try
      {
        byte[] buffer = blob.getBytes(1, (int)blob.length());
        return buffer;
      }
      catch (Exception e)
      {
        LogMgr.logError(new CallerInfo(){}, "Error retrieving blob value", e);
        return null;
      }
    }
    else if (value instanceof byte[] ba)
    {
      return ba;
    }
    else if (value instanceof File file)
    {
      InputStream in = null;
      try
      {
        in = new BufferedInputStream(new FileInputStream(file));
        byte[] buff = FileUtil.readBytes(in);
        return buff;
      }
      catch (Exception e)
      {
        LogMgr.logError(new CallerInfo(){}, "Error retrieving blob value", e);
        return null;
      }
    }
    else if (value instanceof String str)
    {
      // this is mainly for SQLite which returns strings from BLOB columns
      String encoding = Settings.getInstance().getDefaultBlobTextEncoding();
      try
      {
        return str.getBytes(encoding);
      }
      catch (Exception ex)
      {
        LogMgr.logError(new CallerInfo(){}, "Could not convert String to a byte array using encoding: " + encoding, ex);
      }
    }
    return null;
  }

  public long getBlobSize(Object value)
  {
    if (value == null) return 0;
    if (value instanceof Blob blob)
    {
      try
      {
        return blob.length();
      }
      catch (Exception e)
      {
        LogMgr.logError(new CallerInfo(){}, "Could not retrieve blob size",e);
      }
    }
    else if (value instanceof File file)
    {
      // can happen if a file has been uploaded through the BlobInfoDialog
      return file.length();
    }
    else if (value instanceof byte[] b)
    {
      return b.length;
    }
    else if (value instanceof String str)
    {
      // this is mainly for SQLite which returns strings from BLOB columns
      return str.length();
    }
    return -1;
  }

  private String convertArray(byte[] value, String encoding)
  {
    String data = null;
    try
    {
      data = new String( value,encoding);
    }
    catch (UnsupportedEncodingException e)
    {
      LogMgr.logError(new CallerInfo(){}, "Could not convert binary to string using encoding: " + encoding, e);
      data = new String(value);
    }
    return data;
  }

  public String getBlobAsString(Object value, String encoding)
  {
    if (value == null) return null;
    if (getBlobSize(value) == 0) return StringUtil.EMPTY_STRING;

    if (value instanceof String str)
    {
      // this is mainly for SQLite which returns strings from BLOB columns
      return str;
    }

    if (encoding == null)
    {
      encoding = Settings.getInstance().getDefaultBlobTextEncoding();
    }

    if (value instanceof Blob blob)
    {
      try
      {
        byte[] buffer = blob.getBytes(1, (int)blob.length());
        return convertArray(buffer, encoding);
      }
      catch (Exception e)
      {
        LogMgr.logError(new CallerInfo(){}, "Error retrieving blob value", e);
        return "";
      }
    }
    else if (value instanceof byte[] ba)
    {
      return convertArray(ba, encoding);
    }
    else if (value instanceof File file)
    {
      Reader in = null;
      try
      {
        File f = file;
        in = EncodingUtil.createReader(f, encoding);
        String s = FileUtil.readCharacters(in);
        return s;
      }
      catch (Exception e)
      {
        LogMgr.logError(new CallerInfo(){}, "Error retrieving blob value", e);
        return "";
      }
    }
    return value.toString();
  }

  public static long saveBlobToFile(Object data, String file)
    throws IOException, SQLException
  {
    OutputStream out = new FileOutputStream(file);
    return saveBlobToFile(data, out);
  }

  public static long saveBlobToFile(Object data, OutputStream out)
    throws IOException, SQLException
  {
    InputStream in = null;
    if (data instanceof java.sql.Blob blob)
    {
      in = blob.getBinaryStream();
    }
    else if (data instanceof byte[] bs)
    {
      in = new ByteArrayInputStream(bs);
    }
    else if (data instanceof File file)
    {
      in = new FileInputStream(file);
    }
    else if (data instanceof InputStream inputStream)
    {
      in = inputStream;
    }

    if (in == null)
    {
      LogMgr.logError(new CallerInfo(){}, "No valid BLOB data found, got " + data.getClass().getName() + " instead", null);
      throw new IOException("No BLOB data found");
    }
    return FileUtil.copy(in, out);
  }

  public void showBlobAsImage(Object value)
  {
    showBlobAsImage(null, value);
  }

  public void showBlobAsImage(Dialog parent, Object value)
  {
    ImageViewer v;
    if (parent != null)
    {
      v = new ImageViewer(parent, ResourceMgr.getString("TxtBlobData"));
    }
    else
    {
      v = new ImageViewer(WbManager.getInstance().getCurrentWindow(), ResourceMgr.getString("TxtBlobData"));
    }

    v.setData(value);
    v.setVisible(true);
  }

  public void showBlobAsText(Object value)
  {
    showBlobAsText(null, value, Settings.getInstance().getDefaultBlobTextEncoding());
  }

  /**
   * Display the blob content as a text with the specified encoding.
   * The window will allow editing of the data, if the user changed the
   * data and closed the window using the OK button, this method will
   * return true. In this case the blob value will be updated with
   * the binary representation of the text using the specified encoding
   */
  public boolean showBlobAsText(Dialog parent, Object value, final String encoding)
  {
    String data = getBlobAsString(value, encoding);
    String title = ResourceMgr.getString("TxtBlobData");
    this.newValue = null;
    final EditWindow w;
    boolean result = false;

    if (parent != null)
    {
      w = new EditWindow(parent, title, data, false, false);
    }
    else
    {
      w = new EditWindow(WbManager.getInstance().getCurrentWindow(), title, data, false, false);
    }

    WbSwingUtilities.invoke(() ->
    {
      w.setInfoText(ResourceMgr.getString("LblFileEncoding") + ": " + encoding);
      w.setVisible(true);
    });

    if (!w.isCancelled())
    {
      data = w.getText();
      try
      {
        if (encoding != null)
        {
          this.newValue = data.getBytes(encoding);
          this.uploadFile = null;
          result = true;
        }
      }
      catch (Exception e)
      {
        this.newValue = null;
        result = false;
        LogMgr.logError(new CallerInfo(){}, "Error converting text to blob", e);
      }
    }

    return result;
  }

  public boolean isChanged()
  {
    return this.newValue != null;
  }

  /**
   * Returns thenew value after the user changed the data in the text window.
   * Returns null if the user did not change the data.
   * @see #showBlobAsText(Dialog, Object, String)
   */
  public byte[] getNewValue()
  {
    return this.newValue;
  }

  public void showBlobInfoDialog(Frame parent, Object blobValue, boolean readOnly)
  {
    BlobInfoDialog d = new BlobInfoDialog(parent, true, readOnly);
    d.setBlobValue(blobValue);
    d.setVisible(true);
    this.uploadFile = d.getUploadedFile();
    this.setToNull = d.setToNull();
    this.newValue = d.getNewValue();
  }
}
