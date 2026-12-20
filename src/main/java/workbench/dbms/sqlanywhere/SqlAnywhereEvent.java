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
package workbench.dbms.sqlanywhere;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;
import java.util.stream.Collectors;

import workbench.db.DbObject;
import workbench.db.WbConnection;

import workbench.sql.DelimiterDefinition;

import workbench.util.StringUtil;

public class SqlAnywhereEvent
  implements DbObject
{
  public static final String TYPE_NAME = "EVENT";
  private String catalog;
  private String schema;
  private String name;
  private String remarks;
  private String condition;
  private String eventType;
  private boolean enabled;
  private String handler;

  // Scheduler information
  private String scheduleName;
  private LocalTime scheduleStartTime;
  private LocalTime scheduleEndTime;
  private LocalDate startDate;
  private String intervalUnits;
  private int intervalAmount = -1;
  private int daysOfMonth = -1;
  private int daysOfWeek = -1;

  public LocalDate getStartDate()
  {
    return startDate;
  }

  public void setScheduleStartDate(LocalDate startDate)
  {
    this.startDate = startDate;
  }

  public LocalTime getScheduleStartTime()
  {
    return scheduleStartTime;
  }

  public void setScheduleStartTime(LocalTime scheduleStartTime)
  {
    this.scheduleStartTime = scheduleStartTime;
  }

  public LocalTime getScheduleEndTime()
  {
    return scheduleEndTime;
  }

  public void setScheduleEndTime(LocalTime scheduleEndTime)
  {
    this.scheduleEndTime = scheduleEndTime;
  }

  public int getIntervalAmount()
  {
    return intervalAmount;
  }

  public void setIntervalAmount(int intervalAmount)
  {
    this.intervalAmount = intervalAmount;
  }

  public int getDaysOfMonth()
  {
    return daysOfMonth;
  }

  public void setDaysOfMonth(int daysOfMonth)
  {
    this.daysOfMonth = daysOfMonth;
  }

  public int getDaysOfWeek()
  {
    return daysOfWeek;
  }

  public void setDaysOfWeek(int daysOfWeek)
  {
    this.daysOfWeek = daysOfWeek;
  }

  public String getIntervalUnits()
  {
    return intervalUnits;
  }

  public void setIntervalUnits(String intervalUnits)
  {
    this.intervalUnits = intervalUnits;
  }

  public String getScheduleName()
  {
    return scheduleName;
  }

  public void setScheduleName(String scheduleName)
  {
    this.scheduleName = scheduleName;
  }

  public String getEventType()
  {
    return eventType;
  }

  public void setEventType(String eventType)
  {
    this.eventType = eventType;
  }

  public String getCondition()
  {
    return condition;
  }

  public void setCondition(String condition)
  {
    this.condition = condition;
  }

  public boolean isEnabled()
  {
    return enabled;
  }

  public void setEnabled(boolean enabled)
  {
    this.enabled = enabled;
  }

  @Override
  public void setCatalog(String catalog)
  {
    this.catalog = catalog;
  }

  @Override
  public String getCatalog()
  {
    return catalog;
  }

  @Override
  public void setSchema(String schema)
  {
    this.schema = schema;
  }

  @Override
  public String getSchema()
  {
    return schema;
  }

  @Override
  public String getObjectType()
  {
    return TYPE_NAME;
  }

  @Override
  public void setName(String name)
  {
    this.name = name;
  }

  @Override
  public String getObjectName()
  {
    return name;
  }

  @Override
  public String getObjectName(WbConnection conn)
  {
    return name;
  }

  public void setHandler(String handler)
  {
    this.handler = handler;
  }

  public String getFullSource(WbConnection con)
  {
    return buildSource(con);
  }

  @Override
  public CharSequence getSource(WbConnection con)
    throws SQLException
  {
    return buildSource(con);
  }

  @Override
  public String getObjectNameForDrop(WbConnection con)
  {
    return getFullyQualifiedName(con);
  }

  @Override
  public String getComment()
  {
    return remarks;
  }

  @Override
  public void setComment(String cmt)
  {
    this.remarks = cmt;
  }

  @Override
  public String getDropStatement(WbConnection con, boolean cascade)
  {
    return null;
  }

  @Override
  public boolean supportsGetSource()
  {
    return true;
  }

  private String buildSource(WbConnection conn)
  {
    String fullSource = "CREATE OR REPLACE EVENT " + getObjectExpression(conn);
    if (StringUtil.isNotBlank(eventType))
    {
      fullSource += "\n  TYPE " + eventType;
    }
    if (StringUtil.isNotBlank(condition))
    {
      fullSource += "\n  WHERE " + condition;
    }
    if (!enabled)
    {
      fullSource += "\n  DISABLE";
    }
    if (StringUtil.isNotBlank(scheduleName))
    {
      fullSource += buildSchedule();
    }
    if (StringUtil.isNotBlank(handler))
    {
      fullSource += "\nHANDLER\n" + handler;
    }

    fullSource +=  ";";

    if (StringUtil.isNotBlank(handler) && handler.contains(";"))
    {
      DelimiterDefinition delim = conn.getAlternateDelimiter();
      if (delim != null && delim.isNonStandard())
      {
        fullSource += "\n\n" + delim.getDelimiter() + "\n";
      }
    }
    return fullSource;
  }

  private String buildSchedule()
  {
    if (this.scheduleName == null) return null;
    String definition = "SCHEDULE " + scheduleName;
    if (scheduleStartTime != null && scheduleEndTime != null)
    {
      definition += "\n  BETWEEN '" + scheduleStartTime.toString() + "' AND '" + scheduleEndTime + "'";
    }
    else if (scheduleStartTime != null)
    {
      definition += "\n  START TIME '" + scheduleStartTime.toString() + "'";
    }
    if (intervalAmount > 0 && StringUtil.isNotBlank(intervalUnits))
    {
      definition += "\n  EVERY " + intervalAmount + " " +
        switch (intervalUnits) {
          case "HH" -> "HOURS";
          case "NN" -> "MINUTES";
          case "SS" -> "SECONDS";
          default -> "";
        };
    }
    if (daysOfWeek > 0)
    {
      definition += "\n  " + buildDaysOfWeek();
    }
    if (startDate != null)
    {
      definition += "\n  START DATE '" + startDate.toString() + "'";
    }
    return definition;
  }

  private String buildDaysOfWeek()
  {
    Map<Integer, String> dayNames = Map.of(0x01, "Sunday", 0x02, "Monday", 0x04, "Tuesday",
                                           0x08, "Wednesday", 0x10, "Thursday", 0x20, "Friday",
                                           0x40, "Saturday");

    String names = dayNames.keySet().
      stream().
      filter(day -> (daysOfWeek & day) == day).
      sorted().
      map(i -> "'" + dayNames.get(i) + "'").
      collect(Collectors.joining(", "));

    String result = "ON ("  + names + ")";
    return result;
  }
}
