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
package workbench.gui.toolbar;

import java.util.ArrayList;
import java.util.List;

import javax.swing.AbstractListModel;

import workbench.gui.actions.WbAction;

public class ActionListModel
  extends AbstractListModel
{
  private final List objects;

  public ActionListModel(List values)
  {
    objects = new ArrayList(values);
  }

  @Override
  public int getSize()
  {
    return objects.size();
  }

  public void set(int index, Object newValue)
  {
    objects.set(index, newValue);
    fireContentsChanged(this, index, index);
  }

  public void addItem(int index, Object value)
  {
    objects.add(index, value);
    fireContentsChanged(this, index, index);
  }

  public void addItem(Object value)
  {
    boolean added = objects.add(value);
    if (added)
    {
      int lastIndex = objects.size() - 1;
      fireContentsChanged(this, lastIndex, lastIndex);
    }
  }

  public void removeItem(int index)
  {
    objects.remove(index);
    fireContentsChanged(this, index, index);
  }

  @Override
  public Object getElementAt(int index)
  {
    return objects.get(index);
  }

  public List<WbAction> getActions()
  {
    List<WbAction> result = new ArrayList<>();
    for (Object obj : objects)
    {
      if (obj instanceof WbAction action)
      {
        result.add(action);
      }
    }
    return result;
  }

  public String getToolbarCommands()
  {
    StringBuilder result = new StringBuilder(objects.size() * 20);
    for (Object obj : objects)
    {
      if (result.length() > 0) result.append(',');
      if (obj instanceof String)
      {
        result.append(ToolbarBuilder.SEPARATOR_KEY);
      }
      else if (obj instanceof WbAction action)
      {
        result.append(action.getActionCommand());
      }
    }
    return result.toString();
  }
}
