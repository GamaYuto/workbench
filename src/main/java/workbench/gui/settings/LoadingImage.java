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
package workbench.gui.settings;

import java.awt.Image;

import javax.swing.ImageIcon;

import workbench.resource.IconMgr;

/**
 * A container to store the name and the real image for the busy icon dropdown.
 */
class LoadingImage
{
  private String imageName;
  private ImageIcon image;

  LoadingImage()
  {

  }

  LoadingImage(String name)
  {
    imageName = name;
    image = IconMgr.getInstance().getLoadingImage(name);
  }

  public void setName(String name)
  {
    imageName = name;
  }

  public String getName()
  {
    return imageName;
  }

  public ImageIcon getImageIcon()
  {
    return image;
  }

  public Image getImage()
  {
    if (image == null) return null;
    return image.getImage();
  }

  public void dispose()
  {
    Image img = getImage();
    if (img != null)
    {
      img.flush();
    }
  }

  @Override
  public boolean equals(Object other)
  {
    if (other instanceof String str)
    {
      return this.imageName.equals(str);
    }
    if (other instanceof LoadingImage li)
    {
      return this.imageName.equals(li.imageName);
    }
    return false;
  }

  @Override
  public int hashCode()
  {
    int hash = 3;
    hash = 31 * hash + (this.imageName != null ? this.imageName.hashCode() : 0);
    return hash;
  }
}
