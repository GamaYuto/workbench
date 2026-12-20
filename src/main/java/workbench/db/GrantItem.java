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

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import workbench.util.CollectionUtil;
import workbench.util.StringUtil;

public class GrantItem
{
  private final String grantee;
  private final String privilege;
  private final boolean grantable;
  private List<String> columns;

  /**
   * Create a new GrantItem.
   *
   * @param to which user received the grant. May not be null.
   * @param what the privilege that was granted to the user <tt>to</tt>. May not be null.
   * @param grantToOthers whether the user may grant the privilege to other users
   */
  public GrantItem(String to, String what, boolean grantToOthers)
  {
    Objects.requireNonNull(to, "A grantee is required");
    Objects.requireNonNull(what, "A privilege is required");
    this.grantee = to;
    this.privilege = what;
    this.grantable = grantToOthers;
  }

  public boolean isItemFor(String privilege, String grantee)
  {
    return StringUtil.equalStringIgnoreCase(this.privilege, privilege) && StringUtil.equalStringIgnoreCase(this.grantee, grantee);
  }

  public boolean isColumnLevelGrant()
  {
    return columns != null && columns.size() > 0;
  }

  public void addColumn(String column)
  {
    if (this.columns == null)
    {
      this.columns = new ArrayList<>();
    }
    this.columns.add(column);
  }

  /**
   * If this grant is on column level, returns the columns for which the privilege was granted.
   *
   * Maybe null.
   */
  public List<String> getColumns()
  {
    return this.columns;
  }

  @Override
  public int hashCode()
  {
    int hash = 5;
    hash = 17 * hash + Objects.hashCode(this.grantee);
    hash = 17 * hash + Objects.hashCode(this.privilege);
    hash = 17 * hash + (this.grantable ? 1 : 0);
    hash = 17 * hash + Objects.hashCode(this.columns);
    return hash;
  }

  @Override
  public boolean equals(Object other)
  {
    try
    {
      GrantItem otherGrant = (GrantItem)other;
      return StringUtil.equalStringIgnoreCase(grantee, otherGrant.grantee) &&
             StringUtil.equalStringIgnoreCase(privilege, otherGrant.privilege) &&
             grantable == otherGrant.grantable &&
             CollectionUtil.equals(columns, columns);
    }
    catch (ClassCastException e)
    {
      return false;
    }
  }

  @Override
  public String toString()
  {
    String cols = CollectionUtil.isEmpty(columns) ? "" : " (" + StringUtil.listToString(columns, ", ", false) + ")";
    return "GRANT " + privilege + cols + " TO " + grantee;
  }

  public String getGrantee() { return grantee; }
  public String getPrivilege() { return privilege; }
  public boolean isGrantable() { return grantable; }

}
