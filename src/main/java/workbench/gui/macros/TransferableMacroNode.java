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
package workbench.gui.macros;

import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.io.IOException;

import javax.swing.tree.TreePath;

/**
 * Handle drag and drop in the profile Tree.
 */
class TransferableMacroNode
  implements Transferable
{
  public static final DataFlavor PROFILE_FLAVOR = new DataFlavor(TreePath.class, "MacroTreeElement");
  private final TreePath[] path;

  TransferableMacroNode(TreePath[] tp)
  {
    path = tp;
  }

  @Override
  public DataFlavor[] getTransferDataFlavors()
  {
    return new DataFlavor[] { PROFILE_FLAVOR };
  }

  @Override
  public boolean isDataFlavorSupported(DataFlavor flavor)
  {
    return (flavor.getRepresentationClass() == PROFILE_FLAVOR.getRepresentationClass());
  }

  @Override
  public synchronized Object getTransferData(DataFlavor flavor)
    throws UnsupportedFlavorException, IOException
  {
    if (isDataFlavorSupported(flavor))
    {
      return path;
    }
    else
    {
      throw new UnsupportedFlavorException(flavor);
    }
  }
}
