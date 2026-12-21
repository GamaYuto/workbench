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
package workbench.ai;

import java.util.HashSet;
import java.util.Set;

import workbench.WbTestCase;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class AiMessagesTest
  extends WbTestCase
{
  public AiMessagesTest()
  {
    super("AiMessagesTest");
  }

  @Test
  public void testEveryKindHasItsOwnText()
  {
    Set<String> texts = new HashSet<>();
    for (AiException.Kind kind : AiException.Kind.values())
    {
      String text = AiMessages.describe(new AiException(kind, ""), "some-model");
      assertFalse(text.isEmpty(), kind.toString());
      assertFalse(text.startsWith("Err"), "the text is missing for " + kind + ": " + text);
      assertTrue(texts.add(text), "the same text is used twice: " + text);
    }
  }

  @Test
  public void testModelNameIsShown()
  {
    String text = AiMessages.describe(new AiException(AiException.Kind.MODEL_NOT_FOUND, ""), "gpt-nonexistent");
    assertTrue(text.contains("gpt-nonexistent"), text);
  }

  @Test
  public void testMessageOfTheServiceIsAppended()
  {
    String text = AiMessages.describe(new AiException(AiException.Kind.RATE_LIMIT, 429, "You exceeded your current quota"), "m");
    assertTrue(text.endsWith("\nYou exceeded your current quota"), text);

    String cancelled = AiMessages.describe(new AiException(AiException.Kind.CANCELLED, "ignored"), "m");
    assertFalse(cancelled.contains("ignored"));
  }
}
