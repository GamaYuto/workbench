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
package workbench.resource;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.text.Format;
import java.text.MessageFormat;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import workbench.WbTestCase;

import workbench.util.CollectionUtil;
import workbench.util.FileUtil;
import workbench.util.StringUtil;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ResourceMgrTest
  extends WbTestCase
{
  private final Locale en = Locale.forLanguageTag("en");
  private final Locale de = Locale.forLanguageTag("de");

  public ResourceMgrTest()
  {
    super("ResourceMgrTest");
  }

  /**
   * Make sure all keys are translated.
   */
  @Test
  public void testTranslation()
  {
    ResourceBundle enBundle = ResourceMgr.getResourceBundle(en);
    ResourceBundle deBundle = ResourceMgr.getResourceBundle(de);
    assertNotNull(enBundle);
    assertNotNull(deBundle);

    Set<String> wrongKeys = CollectionUtil.caseInsensitiveSet();
    InputStream in = getClass().getResourceAsStream("ignore_keys.txt");
    List<String> keys = FileUtil.getLines(new BufferedReader(new InputStreamReader(in)), true);

    Set<String> ignoredKeys = CollectionUtil.caseInsensitiveSet();
    ignoredKeys.addAll(keys);

    Set<String> allKeys = CollectionUtil.caseInsensitiveSet();
    allKeys.addAll(enBundle.keySet());
    allKeys.addAll(deBundle.keySet());

    Set<String> wrongParameters = CollectionUtil.caseInsensitiveSet();
    for (String key : allKeys)
    {
      if (ignoredKeys.contains(key)) continue;

      String enValue = getString(enBundle, key);
      String deValue = getString(deBundle, key);

      if (StringUtil.isBlank(enValue) || StringUtil.isBlank(deValue) || enValue.equals(deValue))
      {
        wrongKeys.add(key + ", en=" + enValue + ", de=" + deValue);
      }
      else
      {
        Set<String> enParms = getParameter(enValue);
        Set<String> deParms = getParameter(deValue);
        if (!enParms.equals(deParms))
        {
          wrongParameters.add(key + " en: " + enParms + ", de:" + deParms);
        }
      }
    }

    if (wrongKeys.size() > 0)
    {
      String keyList = wrongKeys.stream().collect(Collectors.joining(", "));
      fail("Translation keys translated: " + keyList);
    }

    if (wrongParameters.size() > 0)
    {
      System.out.println("Keys with wrong parameter definition:");
      for (String key : wrongParameters)
      {
        System.out.println("  Parameter mismatch for " + key);
      }
      fail ("Not all parameters match between German and English");
    }
  }

  private String getString(ResourceBundle bundle, String key)
  {
    try
    {
      return bundle.getString(key);
    }
    catch (Exception ex)
    {
      return null;
    }
  }

  @Test
  public void testQuoting()
  {
    ResourceBundle enBundle = ResourceMgr.getResourceBundle(en);
    checkQuoting(enBundle);
    ResourceBundle deBundle = ResourceMgr.getResourceBundle(de);
    checkQuoting(deBundle);
  }

  private void checkQuoting(ResourceBundle bundle)
  {
    Pattern p = Pattern.compile("\\s+'\\{[0-9]+\\}'\\s+");
    for (String key : bundle.keySet())
    {
      String value = bundle.getString(key);
      Matcher m = p.matcher(value);
      if (m.find())
      {
        fail("Key=" + key + " for language " + bundle.getLocale() + " uses incorrect single quotes for parameter marker");
      }
    }
  }

  @Test
  public void testSpanishLanguage()
  {
    Locale es = Locale.forLanguageTag("es");
    ResourceBundle esBundle = ResourceMgr.getResourceBundle(es);
    ResourceBundle enBundle = ResourceMgr.getResourceBundle(en);
    assertNotNull(esBundle);

    // Spanish must be offered as a GUI language
    boolean offered = Settings.getInstance().getLanguages().stream().anyMatch(l -> l.getLocale().getLanguage().equals("es"));
    assertTrue(offered, "Spanish is not in the list of available languages");

    assertEquals("Archivos Markdown", esBundle.getString("TxtFileFilterMarkdown"));
    assertEquals("Idioma", esBundle.getString("LblLanguage"));
    assertNotEquals(enBundle.getString("LblLanguage"), esBundle.getString("LblLanguage"));
  }

  /**
   * Every key that is translated for German must also be available in Spanish
   * (except for the keys that are identical in all languages, see ignore_keys.txt).
   */
  @Test
  public void testSpanishIsComplete()
    throws Exception
  {
    Properties spanish = new Properties();
    try (InputStream in = ResourceMgr.class.getResourceAsStream("/language/wbstrings_es.properties"))
    {
      assertNotNull(in, "Spanish resource file not found");
      spanish.load(in);
    }
    ResourceBundle enBundle = ResourceMgr.getResourceBundle(en);

    List<String> ignored = FileUtil.getLines(new BufferedReader(new InputStreamReader(getClass().getResourceAsStream("ignore_keys.txt"))), true);
    Set<String> ignoredKeys = CollectionUtil.caseInsensitiveSet();
    ignoredKeys.addAll(ignored);

    Set<String> missing = CollectionUtil.caseInsensitiveSet();
    for (String key : enBundle.keySet())
    {
      if (ignoredKeys.contains(key)) continue;
      if (!spanish.containsKey(key)) missing.add(key);
    }
    assertTrue(missing.isEmpty(), "Keys missing in the Spanish translation: " + missing);
  }

  /**
   * The Spanish file must not contain keys that do not exist,
   * and the parameters must match the English text.
   */
  @Test
  public void testSpanishKeys()
    throws Exception
  {
    Properties spanish = new Properties();
    try (InputStream in = ResourceMgr.class.getResourceAsStream("/language/wbstrings_es.properties"))
    {
      assertNotNull(in, "Spanish resource file not found");
      spanish.load(in);
    }
    ResourceBundle enBundle = ResourceMgr.getResourceBundle(en);

    Set<String> unknownKeys = CollectionUtil.caseInsensitiveSet();
    Set<String> wrongParameters = CollectionUtil.caseInsensitiveSet();
    for (String key : spanish.stringPropertyNames())
    {
      String esValue = spanish.getProperty(key);
      if (StringUtil.isBlank(esValue))
      {
        wrongParameters.add(key + " is empty");
      }
      else if (!enBundle.containsKey(key))
      {
        unknownKeys.add(key);
      }
      else if (!getParameter(enBundle.getString(key)).equals(getParameter(esValue)))
      {
        wrongParameters.add(key);
      }
    }
    assertTrue(unknownKeys.isEmpty(), "Spanish keys that do not exist in the English file: " + unknownKeys);
    assertTrue(wrongParameters.isEmpty(), "Spanish keys with empty value or parameters that differ from English: " + wrongParameters);
  }

  private Set<String> getParameter(String message)
  {
    Set<String> result = CollectionUtil.caseInsensitiveSet();

    // first find all %foobar% parameters
    Pattern oldParms = Pattern.compile("\\%[a-zA-Z]+\\%");
    Matcher m = oldParms.matcher(message);
    while (m.find())
    {
      String name = message.substring(m.start(), m.end());
      result.add(name);
    }
    if (result.size() > 0)
    {
      return result;
    }

    if (message.contains("{0"))
    {
      MessageFormat fmt = new MessageFormat(message);
      Format[] params = fmt.getFormatsByArgumentIndex();
      if (params != null && params.length> 0)
      {
        for (int i=0; i < params.length; i++)
        {
          result.add(String.valueOf(i));
        }
      }
    }
    return result;
  }
}
