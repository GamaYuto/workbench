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
package workbench.gui.dbobjects.objecttree;


import workbench.resource.DbExplorerSettings;
import workbench.resource.Settings;

import workbench.util.StringUtil;


public class DbTreeSettings
{
  public static final String SETTINGS_PREFIX = "workbench.gui.dbtree.";

  public static boolean allowSourceEditing()
  {
    return Settings.getInstance().getBoolProperty(SETTINGS_PREFIX + "allow.source.edit", DbExplorerSettings.allowSourceEditing());
  }

  public static boolean sortColumnsByName()
  {
    return Settings.getInstance().getBoolProperty(SETTINGS_PREFIX + "columns.sort.name", false);
  }

  public static void setSortColumnsByName(boolean flag)
  {
    Settings.getInstance().setProperty(SETTINGS_PREFIX + "columns.sort.name", flag);
  }

  public static String getRowCountFormatString()
  {
    return StringUtil.trimToNull(Settings.getInstance().getProperty(SETTINGS_PREFIX + "rowcount.formatstring", null));
  }

  public static String getRowCountGroupSymbol()
  {
    return Settings.getInstance().getProperty(SETTINGS_PREFIX + "rowcount.groupsymbol", Settings.getInstance().getDecimalGroupCharacter());
  }

  public static boolean useIntegerFormatterForRowCount()
  {
    return Settings.getInstance().getBoolProperty(SETTINGS_PREFIX + "rowcount.global.integer.format", false);
  }

  public static ComponentPosition getDbComponentPosition()
  {
    String pos = Settings.getInstance().getProperty(SETTINGS_PREFIX + "position", ComponentPosition.left.name());
    try
    {
      return ComponentPosition.valueOf(pos);
    }
    catch (Throwable th)
    {
      return ComponentPosition.left;
    }
  }

  public static boolean useTabConnection()
  {
    return Settings.getInstance().getBoolProperty(SETTINGS_PREFIX + "use.tab.connection", true);
  }

  public static void setUseTabConnection(boolean flag)
  {
    Settings.getInstance().setProperty(SETTINGS_PREFIX + "use.tab.connection", flag);
  }

  public static void setDbComponentPosition(ComponentPosition pos)
  {
    Settings.getInstance().setProperty(SETTINGS_PREFIX + "position", pos.name());
  }

  public static boolean getFilterWhileTyping()
  {
    return Settings.getInstance().getBoolProperty(SETTINGS_PREFIX + "quickfilter", true);
  }

  public static void setFilterWhileTyping(boolean flag)
  {
    Settings.getInstance().setProperty(SETTINGS_PREFIX + "quickfilter", flag);
  }

  public static boolean showCountRowsAction()
  {
    return Settings.getInstance().getBoolProperty(SETTINGS_PREFIX + "count.rows.visible", false);
  }

  public static void setShowCountRowsAction(boolean flag)
  {
    Settings.getInstance().setProperty(SETTINGS_PREFIX + "count.rows.visible", flag);
  }

  public static boolean removeColumnQuotesForDisplay()
  {
    return Settings.getInstance().getBoolProperty(SETTINGS_PREFIX + "columns.remove.quotes", true);
  }

  /**
   * Controls if the SELECT statement for displaying a table's data through drag and drop
   * should use the full column list.
   *
   * If this is true the columns for a dropped table will be retrieved and the generated
   * SQL will include all columns explicitely. This enables the use of the expression
   * replacement for certain data types.
   *
   * This can be overwritten on a per DBMS basis in order to work around JDBC drivers which
   * are slow when retrieving column information.
   *
   * @param dbId the current DBID
   *
   * @return true if columns should be named explicitely
   */
  public static boolean useColumnListForTableDataDisplay(String dbId)
  {
    String prop = "tabledata.select.use.columns";
    String dbValue = Settings.getInstance().getProperty(SETTINGS_PREFIX + dbId + "."+ prop, null);
    if (dbValue != null)
    {
      return StringUtil.stringToBool(dbValue);
    }
    return Settings.getInstance().getBoolProperty(SETTINGS_PREFIX + prop, true);
  }

  /**
   * The number of rows that are retrieved when the user chooses to display "only the first rows" of a table
   * through the context menu of the DbTree.
   */
  public static int getTableDataMaxRows()
  {
    int rows = Settings.getInstance().getIntProperty(SETTINGS_PREFIX + "tabledata.maxrows", 100);
    return rows > 0 ? rows : 100;
  }

  public static boolean autoExpandFilteredNodes()
  {
    return Settings.getInstance().getBoolProperty(SETTINGS_PREFIX + "filter.autoexpand", true);
  }

  public static boolean autoLoadSchemasOnFind(String dbid)
  {
    boolean global = Settings.getInstance().getBoolProperty(SETTINGS_PREFIX + "findobject.autoload", true);
    return Settings.getInstance().getBoolProperty(SETTINGS_PREFIX + dbid + ".findobject.autoload", global);
  }

  public static boolean useAutocommit(String dbid)
  {
    return Settings.getInstance().getBoolProperty(SETTINGS_PREFIX + dbid + ".autocommit", true);
  }

  public static boolean applyTypeFilterForGlobalObjects()
  {
    return Settings.getInstance().getBoolProperty(SETTINGS_PREFIX + "typefilter.global.enabled", false);
  }
}
