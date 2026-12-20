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

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import workbench.interfaces.ScripterOutput;
import workbench.log.CallerInfo;
import workbench.log.LogMgr;
import workbench.resource.ResourceMgr;

import workbench.db.DbObject;
import workbench.db.ScriptSection;

import workbench.util.StringUtil;
import workbench.util.WbFile;

public class MultiFileTextOutput
  implements ScripterOutput
{
  private final File outputDir;
  private final Charset encoding;

  private PrintWriter currentOutput;
  private File currentOutputFile;
  private int sequenceNr;
  private int objectCount;
  private final Map<String, List<String>> generatedFilesByType = new HashMap<>();
  private boolean useFilePrefix;
  private boolean writeWrapperScript = true;

  public MultiFileTextOutput(File dir, Charset encoding)
  {
    this.outputDir = dir;
    this.encoding = encoding;
    if (!this.outputDir.exists())
    {
      LogMgr.logInfo(new CallerInfo(){}, "Output directory " + WbFile.getPathForLogging(this.outputDir) + " does not exist. Creating");
      this.outputDir.mkdirs();
    }
  }

  public void setWriteWrapperScript(boolean writeWrapperScript)
  {
    this.writeWrapperScript = writeWrapperScript;
  }

  public void setUseFilePrefix(boolean useFilePrefix)
  {
    this.useFilePrefix = useFilePrefix;
  }

  @Override
  public void objectStart(DbObject dbo)
  {
    objectCount++;
    String fname = StringUtil.makeFilename(dbo.getObjectName(), false) + ".sql";
    openNewOutputFile(dbo.getObjectType(), fname);
  }

  @Override
  public void objectEnd(DbObject dbo)
  {
    closeCurrentFile();
  }

  @Override
  public void sectionStart(ScriptSection section)
  {
    if (section == ScriptSection.AfterAllTables)
    {
      openNewOutputFile("TABLE", "dependent_objects.sql");
    }
    else if (section == ScriptSection.BeforeForeignKeys)
    {
      openNewOutputFile("TABLE", "foreign_keys.sql");
    }
  }

  @Override
  public void sectionEnd(ScriptSection section)
  {
    closeCurrentFile();
  }

  @Override
  public void scriptingFinished()
  {
    closeCurrentFile();
    if (writeWrapperScript)
    {
      writeWrapperScripts();
    }
  }

  private void writeWrapperScripts()
  {
    for (Map.Entry<String, List<String>> entry : generatedFilesByType.entrySet())
    {
      writeWrapper(entry.getKey(), entry.getValue());
    }
  }

  private void writeWrapper(String type, List<String> files)
  {
    File wrapper = new File(outputDir, "WbInclude_all_" + StringUtil.makeFilename(type, true) + ".sql");
    try (PrintWriter pw = new PrintWriter(new FileWriter(wrapper, encoding)))
    {
      for (String fname : files)
      {
        WbFile toInclude = new WbFile(fname);
        if (toInclude.exists())
        {
          pw.println(WbInclude.VERB + " -" + CommonArgs.ARG_FILE + "=\"" + toInclude.getFullPath() + ";");
        }
      }
    }
    catch (IOException io)
    {
      LogMgr.logError(new CallerInfo(){}, "Could not write wrapper script for type: " + type, io);
    }
  }

  @Override
  public void append(CharSequence text)
  {
    if (text == null) return;
    String s = text.toString();
    this.currentOutput.write(s);
  }

  @Override
  public String getSummary()
  {
    return ResourceMgr.getFormattedString("MsgObjectsWritten", objectCount, WbFile.getFullPath(outputDir));
  }

  private void openNewOutputFile(String type, String fname)
  {
    closeCurrentFile();

    if (useFilePrefix)
    {
      String nr = String.format("%05d", ++sequenceNr);
      currentOutputFile = new File(outputDir, nr + "_" + fname);
    }
    else
    {
      currentOutputFile = new File(outputDir, fname);
    }

    try
    {
      currentOutput = new PrintWriter(new FileWriter(currentOutputFile, encoding));
      addOutputFile(type, currentOutputFile);
    }
    catch (IOException io)
    {
      throw new RuntimeException("Could not open output file " + currentOutputFile.getAbsolutePath(), io);
    }
  }

  private void addOutputFile(String type, File out)
  {
    if (out != null)
    {
      List<String> files = generatedFilesByType.computeIfAbsent(type, k -> new ArrayList<>());
      files.add(WbFile.getFullPath(out));
    }
  }

  @Override
  public void close()
  {
    closeCurrentFile();
  }

  private void closeCurrentFile()
  {
    if (this.currentOutput != null)
    {
      this.currentOutput.close();
      this.currentOutput = null;
      if (currentOutputFile != null && currentOutputFile.length() == 0)
      {
        currentOutputFile.delete();
      }
      currentOutputFile = null;
    }

  }
}
