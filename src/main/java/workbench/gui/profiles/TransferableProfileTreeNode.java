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
package workbench.gui.profiles;

import java.io.Serializable;

import javax.swing.tree.TreePath;

public class TransferableProfileTreeNode
  implements Serializable
{
  private final TreePath[] path;
  private final String sourceName;

  public TransferableProfileTreeNode(TreePath[] tp, ProfileTree source)
  {
    path = tp;
    sourceName = source.getName();
  }

  public TreePath[] getPath()
  {
    return path;
  }

  public String getSourceName()
  {
    return sourceName;
  }
}
