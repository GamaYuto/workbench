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
package workbench.db.objectcache;

import workbench.resource.ResourceMgr;

public enum ObjectCacheStorage
{
  /**
   * Always create a local storage for the completion cache.
   */
  always("TxtObjCacheAlways"),

  /**
   * Never create a local storage for the completion cache.
   */
  never("TxtObjCacheNever"),

  /**
   * The connection profile defines whether or not to create a local storage for the completion cache.
   */
  profile("TxtObjCacheProfile");

  private final String label;

  private ObjectCacheStorage(String resourceKey)
  {
    this.label = ResourceMgr.getString(resourceKey);
  }

  @Override
  public String toString()
  {
    return label;
  }
}
