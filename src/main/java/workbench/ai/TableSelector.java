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

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Chooses the tables that are most likely needed to answer a request.
 * <br/>
 * This is only used for very large schemas, where the columns of all tables can not be sent to the AI.
 * The words of the request are compared with the words in the table names: <tt>clientes</tt> finds
 * <tt>cliente</tt> and <tt>CLIENTE_DIRECCION</tt>, upper and lower case and accents do not matter.
 */
public class TableSelector
{
  private static final int MIN_KEYWORD_LENGTH = 3;
  private static final int MIN_PREFIX_LENGTH = 4;

  private static final Set<String> STOP_WORDS = Set.of(
    // Spanish
    "los", "las", "del", "una", "uno", "unos", "unas", "con", "por", "para", "que", "como", "dame", "muestra",
    "mostrar", "quiero", "necesito", "todos", "todas", "todo", "cada", "entre", "desde", "hasta", "donde",
    "cuando", "cual", "cuales", "sobre", "este", "esta", "estos", "estas", "mas", "menos", "mayor", "menor",
    "hay", "son", "fue", "sin", "sus", "mis", "tus", "lista", "listar", "trae", "traer", "consulta", "cuantos",
    "cuantas", "tengan", "tiene", "tienen", "ordenados", "ordenado", "mismo", "misma", "pero", "solo",
    // English
    "the", "and", "for", "with", "show", "list", "get", "all", "each", "from", "that", "which", "where", "who",
    "how", "many", "much", "per", "not", "are", "was", "were", "has", "have", "had", "than", "more", "less",
    "into", "over", "under", "between", "give", "need", "want", "what", "when", "last", "first", "top",
    "select", "order", "group", "having", "join", "sorted", "only");

  private TableSelector()
  {
  }

  /**
   * Returns the meaningful words of a request: lower case, without accents, without very short words and
   * without common words like "the" or "los".
   */
  public static Set<String> keywords(String request)
  {
    Set<String> result = new LinkedHashSet<>();
    if (request == null) return result;

    for (String word : normalize(request).split("[^a-z0-9]+"))
    {
      if (word.length() < MIN_KEYWORD_LENGTH) continue;
      if (STOP_WORDS.contains(word)) continue;
      result.add(stem(word));
    }
    return result;
  }

  /**
   * Returns the words a table name consists of, e.g. <tt>LINEA_PEDIDO</tt> and <tt>lineaPedido</tt> both
   * result in <tt>linea</tt> and <tt>pedido</tt>.
   */
  static List<String> nameTokens(String name)
  {
    List<String> result = new ArrayList<>();
    if (name == null) return result;

    String separated = name.replaceAll("([a-z0-9])([A-Z])", "$1 $2");
    for (String token : normalize(separated).split("[^a-z0-9]+"))
    {
      if (!token.isEmpty()) result.add(stem(token));
    }
    return result;
  }

  /**
   * Chooses the names that match the request best.
   *
   * @param names    the names of all tables (and views)
   * @param request  what the user asked for
   * @param max      the maximum number of names to return
   * @return the matching names, the best match first. Names without any match are never returned.
   */
  public static List<String> select(Collection<String> names, String request, int max)
  {
    List<String> result = new ArrayList<>();
    Set<String> keywords = keywords(request);
    if (keywords.isEmpty() || max <= 0) return result;

    List<String> best = new ArrayList<>();
    List<Integer> scores = new ArrayList<>();
    for (String name : names)
    {
      int score = score(name, keywords);
      if (score <= 0) continue;

      // keep the list sorted: the highest score first, the original order for the same score
      int pos = scores.size();
      while (pos > 0 && scores.get(pos - 1) < score) pos--;
      scores.add(pos, score);
      best.add(pos, name);
    }

    for (int i = 0; i < best.size() && i < max; i++)
    {
      result.add(best.get(i));
    }
    return result;
  }

  static int score(String name, Set<String> keywords)
  {
    List<String> tokens = nameTokens(name);
    if (tokens.isEmpty()) return 0;

    String joined = String.join("", tokens);
    int score = 0;
    for (String keyword : keywords)
    {
      if (joined.equals(keyword))
      {
        score += 2;
        continue;
      }
      for (String token : tokens)
      {
        if (matches(token, keyword))
        {
          score++;
          break;
        }
      }
    }
    return score;
  }

  /**
   * Two words match if they are the same, or if one starts with the other (<tt>clientes</tt> and <tt>cliente</tt>).
   * Very short words only match when they are equal.
   */
  static boolean matches(String a, String b)
  {
    if (a.equals(b)) return true;
    if (Math.min(a.length(), b.length()) < MIN_PREFIX_LENGTH) return false;
    return a.startsWith(b) || b.startsWith(a);
  }

  private static String normalize(String text)
  {
    String decomposed = Normalizer.normalize(text, Normalizer.Form.NFD);
    return decomposed.replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
  }

  private static String stem(String word)
  {
    // categories -> category
    if (word.length() > 4 && word.endsWith("ies")) return word.substring(0, word.length() - 3) + "y";
    return word;
  }
}
