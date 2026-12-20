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
package workbench.db.importer;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.util.WbFile;

public class XmlTableNameResolver
  implements TablenameResolver
{
  private final String encoding;

  public XmlTableNameResolver(String enc)
  {
    this.encoding = enc;
  }

  @Override
  public String getTableName(WbFile f)
  {
    String tablename = f.getFileName();
    ImportFileHandler handler = new ImportFileHandler();
    try
    {
      handler.setMainFile(f, this.encoding);
      XmlTableDefinitionParser parser = new XmlTableDefinitionParser(handler);
      tablename = parser.getTableName();
    }
    catch (Exception ex)
    {
      LogMgr.logError(new CallerInfo(){}, "Error retrieving table name", ex);
    }
    finally
    {
      handler.done();
    }
    return tablename;
  }

}
