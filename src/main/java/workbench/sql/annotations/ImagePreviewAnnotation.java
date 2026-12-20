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
package workbench.sql.annotations;

import java.awt.Dimension;
import java.util.List;

import workbench.resource.Settings;

import workbench.gui.components.WbTable;

import workbench.storage.DataStore;

import workbench.util.ArgumentParser;
import workbench.util.StringUtil;

/**
 * An annotation to display a result column as an image preview.
 *
 */
public class ImagePreviewAnnotation
  extends WbAnnotation
{
  public static final String COLUMN_NAME = "column";
  public static final String PREVIEW_SIZE = "previewSize";
  public static final String ANNOTATION = "WbImagePreview";

  private Dimension previewSize;

  public ImagePreviewAnnotation()
  {
    super(ANNOTATION);
  }

  public Dimension getPreviewsize()
  {
    return previewSize;
  }

  @Override
  public void setValue(String value)
  {
    if (StringUtil.isBlank(value))
    {
      super.setValue(null);
    }
    else
    {
      ArgumentParser parser = new ArgumentParser(false);
      parser.addArgument(COLUMN_NAME);
      parser.addArgument(PREVIEW_SIZE);
      parser.parse(value);
      previewSize = Settings.parseDimensionString(parser.getValue(PREVIEW_SIZE, "32,32"));
      super.setValue(parser.getValue(COLUMN_NAME));
    }
  }

  public static void checkImagePreview(WbTable table)
  {
    if (table == null) return;
    DataStore ds = table.getDataStore();
    if (ds == null || ds.getGeneratingSql() == null) return;

    List<WbAnnotation> annotations = WbAnnotation.readAllAnnotations(ds.getGeneratingSql(), new ImagePreviewAnnotation());
    for (WbAnnotation annotation : annotations)
    {
      if (annotation instanceof ImagePreviewAnnotation preview)
      {
        table.enableImagePreview(preview.getValue(), preview.getPreviewsize());
      }
    }
  }
}
