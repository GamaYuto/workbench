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
package workbench.sql.annotations;

import java.awt.Dimension;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class WbAnnotationTest
{
  public WbAnnotationTest()
  {
  }

  @Test
  public void testePreview()
  {
    ImagePreviewAnnotation previewAnnotation = new ImagePreviewAnnotation();
    String sql =
      """
      -- @WbImagePreview column=logo previewSize=32,32
      """;
    List<WbAnnotation> annotations = WbAnnotation.readAllAnnotations(sql, previewAnnotation);
    assertEquals("logo", annotations.get(0).getValue());
    assertEquals(new Dimension(32,32), ((ImagePreviewAnnotation)annotations.get(0)).getPreviewsize());
  }

  @Test
  public void testFindAnnotation()
  {
    ScrollAnnotation s1 = new ScrollAnnotation();
    List<WbAnnotation> list = List.of(new MacroAnnotation(), s1, new ResultNameAnnotation());
    ScrollAnnotation scroll = WbAnnotation.findAnnotation(list, ScrollAnnotation.class);
    assertNotNull(scroll);
    assertEquals(s1, scroll);
  }

  @Test
  public void testGetAnnotationValue()
  {
    String sql = "/* test select */\nSELECT * FROM dummy;";
    WbAnnotation p = new ScrollAnnotation();
    String name = p.getAnnotationValue(sql);
    assertNull(name);

    sql = "/**@WbScrollTo end*/\nSELECT * FROM dummy;";
    name = p.getAnnotationValue(sql);
    assertEquals("end", name);

    sql = "\n\n  \n-- @WbScrollTo top \nSELECT * FROM dummy;";
    name = p.getAnnotationValue(sql);
    assertEquals("top", name);
  }

  @Test
  public void testGetAllAnnotations()
  {
    String sql = "\n  \n-- @" + MacroAnnotation.ANNOTATION + " name='someMacro'";
    List<WbAnnotation> annotations = WbAnnotation.readAllAnnotations(sql, new MacroAnnotation());
    assertNotNull(annotations);
    assertEquals(1, annotations.size());
    assertEquals("someMacro", annotations.get(0).getValue());

    sql =
      "\n\n" +
      "-- @" + MacroAnnotation.ANNOTATION + " name='someMacro'\n" +
      "-- @" + MacroAnnotation.ANNOTATION + " name=\"Another Macro\"\n";

    annotations = WbAnnotation.readAllAnnotations(sql, new MacroAnnotation());
    assertNotNull(annotations);
    assertEquals(2, annotations.size());
    assertEquals("someMacro", annotations.get(0).getValue());
    assertEquals("Another Macro", annotations.get(1).getValue());
  }

}
