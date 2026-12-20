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

package workbench.gui.settings;

import workbench.resource.ResourceMgr;

public class EnumEntry<E>
{
  private final E entry;
  private final String label;

  public EnumEntry(E value, String resourceKey)
  {
    this.entry = value;
    this.label = ResourceMgr.getString(resourceKey);
  }

  public E getEntry()
  {
    return entry;
  }

  @Override
  public String toString()
  {
    return label;
  }

}
