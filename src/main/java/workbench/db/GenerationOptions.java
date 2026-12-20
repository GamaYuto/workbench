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

public class GenerationOptions
{
  private boolean includeDependencies;
  private boolean includeGrants;
  private DropType dropType;

  public GenerationOptions()
  {
  }

  public GenerationOptions(boolean includeDependencies, boolean includeGrants)
  {
    this.includeDependencies = includeDependencies;
    this.includeGrants = includeGrants;
  }

  public boolean getIncludeDependencies()
  {
    return includeDependencies;
  }

  public void setIncludeDependencies(boolean includeDependencies)
  {
    this.includeDependencies = includeDependencies;
  }

  public boolean getIncludeGrants()
  {
    return includeGrants;
  }

  public void setIncludeGrants(boolean includeGrants)
  {
    this.includeGrants = includeGrants;
  }

  public DropType getDropType()
  {
    return dropType == null ? DropType.none : dropType;
  }

  public void setDropType(DropType dropType)
  {
    this.dropType = dropType;
  }

  public static GenerationOptions defaultOptions()
  {
    return new GenerationOptions();
  }
}
