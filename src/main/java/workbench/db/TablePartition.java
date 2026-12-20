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
package workbench.db;

import java.io.Serializable;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import workbench.util.SqlUtil;
import workbench.util.StringUtil;

public class TablePartition
  implements DbObject, Serializable
{
  private String catalog;
  private String schema;
  private String partitionName;
  private String comment;
  private boolean isSubPartition;
  private List<? extends TablePartition> subPartitions;
  private SubPartitionState subPartitionState = SubPartitionState.unknown;
  private String definition;
  private String subPartitionsStrategy;
  private String partitionStrategy;

  private String selectExpression;

  // The table to which this partition belongs to
  protected final TableIdentifier baseTable;

  public TablePartition(TableIdentifier baseTable)
  {
    this.baseTable = baseTable;
  }

  public TableIdentifier getBaseTable()
  {
    return baseTable;
  }

  public void setSelectExpression(String expression)
  {
    this.selectExpression = expression;
  }

  /**
   * Returns a table expression that can be used in a FROM clause
   * to retrieve data for this partition.
   *
   * @return null if this is not supported
   */
  public String getSelectExpression(WbConnection conn)
  {
    return selectExpression;
  }

  public TableIdentifier getSelectableObject()
  {
    return null;
  }

  @Override
  public boolean isSelectable()
  {
    return StringUtil.isNotBlank(this.selectExpression) || this.getSelectableObject() != null;
  }

  @Override
  public void setCatalog(String catalog)
  {
    this.catalog = catalog;
  }

  @Override
  public void setSchema(String schema)
  {
    this.schema = schema;
  }

  public String getSubPartitionStrategy()
  {
    return subPartitionsStrategy;
  }

  public void setSubPartitionStrategy(String type)
  {
    this.subPartitionsStrategy = type;
  }

  public String getPartitionStrategy()
  {
    return partitionStrategy;
  }

  public void setPartitionStrategy(String partitionStrategy)
  {
    this.partitionStrategy = partitionStrategy;
  }

  public String getDefinition()
  {
    return definition;
  }

  public void setDefinition(String definition)
  {
    this.definition = definition;
  }

  @Override
  public void setName(String partitionName)
  {
    this.partitionName = partitionName;
  }

  public SubPartitionState getSubPartitionState()
  {
    return subPartitionState;
  }

  public void setSubPartitionState(SubPartitionState state)
  {
    this.subPartitionState = state == null ? SubPartitionState.unknown : state;
  }

  public void setComments(String comments)
  {
    this.comment = comments;
  }

  public void setIsSubPartition(boolean isSubPartition)
  {
    this.isSubPartition = isSubPartition;
  }

  public boolean isSubPartition()
  {
    return isSubPartition;
  }

  public void setSubPartitions(List<? extends TablePartition> partitions)
  {
    if (partitions == null)
    {
      this.subPartitions = null;
    }
    else
    {
      this.subPartitions = new ArrayList<>(partitions);
    }
  }

  public List<? extends TablePartition> getSubPartitions()
  {
    if (subPartitions == null) return null;
    return Collections.unmodifiableList(subPartitions);
  }

  @Override
  public String getCatalog()
  {
    return catalog;
  }

  @Override
  public String getSchema()
  {
    return schema;
  }

  @Override
  public String getObjectType()
  {
    return PartitionLister.PARTITION_TYPE_NAME;
  }

  @Override
  public String getObjectName()
  {
    return partitionName;
  }

  @Override
  public String getObjectName(WbConnection conn)
  {
    if (conn == null) return SqlUtil.quoteObjectname(this.partitionName);
    return conn.getMetadata().quoteObjectname(this.partitionName);
  }

  @Override
  public String getObjectExpression(WbConnection conn)
  {
    return new TableIdentifier(catalog, schema, partitionName).getObjectExpression(conn);
  }

  @Override
  public String getFullyQualifiedName(WbConnection conn)
  {
    return SqlUtil.fullyQualifiedName(conn, this);
  }

  @Override
  public CharSequence getSource(WbConnection con)
    throws SQLException
  {
    return definition;
  }

  @Override
  public String getObjectNameForDrop(WbConnection con)
  {
    return getFullyQualifiedName(con);
  }

  @Override
  public String getComment()
  {
    return comment;
  }

  @Override
  public void setComment(String cmt)
  {
    this.comment = cmt;
  }

  @Override
  public String getDropStatement(WbConnection con, boolean cascade)
  {
    return null;
  }

  @Override
  public boolean supportsGetSource()
  {
    return definition != null;
  }

}
