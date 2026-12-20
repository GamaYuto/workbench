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

package workbench.util;

import java.awt.Dimension;
import java.awt.Image;
import java.awt.image.ImageObserver;

import static java.awt.Image.*;
public class ImageScaler {

  public static Image scaleImage(Image toScale, Dimension fitInto, ImageObserver observer)
  {
    if (toScale == null || fitInto == null) return toScale;
    int width = toScale.getWidth(observer);
    int height = toScale.getHeight(observer);
    Dimension imgSize = new Dimension(width, height);
    double scaleFactor = getScaleFactorToFit(imgSize, fitInto);
    return toScale.getScaledInstance((int)(width * scaleFactor), (int)(height * scaleFactor), SCALE_FAST);
  }

  private static double getScaleFactor(int originalSize, int targetSize)
  {
    double scale = 1;
    if (originalSize > targetSize)
    {
      scale = (double)targetSize / (double)originalSize;
    }
    else
    {
      scale = (double)targetSize / (double)originalSize;
    }
    return scale;
  }

  public static double getScaleFactorToFit(Dimension original, Dimension toFit)
  {
    double scale = 1d;
    if (original != null && toFit != null)
    {
      double scaleWidth = getScaleFactor(original.width, toFit.width);
      double scaleHeight = getScaleFactor(original.height, toFit.height);
      scale = Math.min(scaleHeight, scaleWidth);
    }
    return scale;
  }
}
