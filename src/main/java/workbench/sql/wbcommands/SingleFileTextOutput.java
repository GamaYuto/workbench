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

import workbench.interfaces.ScripterOutput;
import workbench.resource.ResourceMgr;

import workbench.util.WbFile;

public class SingleFileTextOutput
  implements ScripterOutput
{
  private PrintWriter currentOutput;
  private final File outputFile;

  public SingleFileTextOutput(File outputFile, Charset encoding)
  {
    this.outputFile = outputFile;
    openOutputFile(encoding);
  }

  @Override
  public void append(CharSequence text)
  {
    if (text == null) return;
    this.currentOutput.write(text.toString());
  }

  private void openOutputFile(Charset encoding)
  {
    try
    {
      currentOutput = new PrintWriter(new FileWriter(outputFile, encoding));
    }
    catch (IOException io)
    {
      throw new RuntimeException("Could not open output file " + outputFile.getAbsolutePath(), io);
    }
  }

  @Override
  public void close()
  {
    closeCurrentFile();
  }

  @Override
  public String getSummary()
  {
    return ResourceMgr.getFormattedString("MsgScriptWritten", WbFile.getFullPath(outputFile));
  }

  private void closeCurrentFile()
  {
    if (this.currentOutput != null)
    {
      this.currentOutput.close();
      this.currentOutput = null;
    }

  }
}
