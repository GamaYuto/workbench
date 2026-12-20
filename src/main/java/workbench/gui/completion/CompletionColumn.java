/*
 * This file is part of SQL Workbench/J, http://www.sql-workbench.net
 *
 * Copyright 2002-2013, Thomas Kellerer
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at.
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * To contact the author please send an email to: support@sql-workbench.net
 *
 */
package workbench.gui.completion;

import workbench.db.ColumnIdentifier;
import workbench.db.WbConnection;

import workbench.util.SqlUtil;
import workbench.util.StringUtil;

public class CompletionColumn
  extends ColumnIdentifier
{
  private final String alias;

  public CompletionColumn(ColumnIdentifier col, String tableAlias)
  {
    super(col.getColumnName(), col.getDataType());
    this.setDbmsType(col.getDbmsType());
    this.setColumnTypeName(col.getColumnTypeName());
    this.setIsNullable(col.isNullable());
    this.setComment(col.getComment());
    this.setGeneratedExpression(col.getGenerationExpression(), col.getGeneratedColumnType());
    this.setSourceTableName(col.getSourceTableName());
    this.setColumnAlias(col.getColumnAlias());
    this.setColumnSize(col.getColumnSize());
    this.setIsPkColumn(col.isPkColumn());
    this.setPosition(col.getPosition());
    this.alias = StringUtil.trimToNull(tableAlias);
  }

  public String getCleanName()
  {
    if (alias == null)
    {
      return SqlUtil.removeObjectQuotes(super.getColumnName());
    }
    return SqlUtil.removeObjectQuotes(alias) + "." + SqlUtil.removeObjectQuotes(super.getColumnName());
  }

  public String getAlias()
  {
    return alias;
  }

  public String getRealColumnName()
  {
    return super.getColumnName();
  }

  @Override
  public String getColumnName()
  {
    if (alias == null)
    {
      return super.getColumnName();
    }
    return alias + "." + super.getColumnName();
  }

  @Override
  public String toString()
  {
    return getColumnName();
  }

  @Override
  public String getColumnName(WbConnection con)
  {
    if (this.alias == null)
    {
      return super.getColumnName(con);
    }
    return alias + "." + super.getColumnName(con);
  }
}
