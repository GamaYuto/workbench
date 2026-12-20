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

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

import workbench.db.ColumnIdentifier;
import workbench.db.DbMetadata;
import workbench.db.DbObject;
import workbench.db.JdbcUtils;
import workbench.db.ObjectListDataStore;
import workbench.db.ObjectListExtender;
import workbench.db.WbConnection;

import workbench.storage.DataStore;

import workbench.util.SqlUtil;
import workbench.util.StringUtil;

/**
 * An object list extender to read events from SAP SQL Anywhere.
 */
public class SqlAnywhereEventReader
  implements ObjectListExtender
{
  @Override
  public List<String> supportedTypes()
  {
    return List.of(SqlAnywhereEvent.TYPE_NAME);
  }

  @Override
  public boolean isDerivedType()
  {
    return false;
  }

  @Override
  public boolean handlesType(String type)
  {
    return SqlAnywhereEvent.TYPE_NAME.equalsIgnoreCase(type);
  }

  @Override
  public DataStore getObjectDetails(WbConnection con, DbObject object)
  {
    return null;
  }

  @Override
  public SqlAnywhereEvent getObjectDefinition(WbConnection con, DbObject name)
  {
    if (con == null || name == null) return null;
    List<SqlAnywhereEvent> events = readEvents(con, name.getSchema(), name.getObjectName());
    if (events.isEmpty()) return null;
    return events.get(0);
  }

  @Override
  public String getObjectSource(WbConnection con, DbObject object)
  {
    if (object instanceof SqlAnywhereEvent evt)
    {
      return evt.getFullSource(con);
    }
    SqlAnywhereEvent event = getObjectDefinition(con, object);
    if (event != null)
    {
      return event.getFullSource(con);
    }
    return null;
  }

  @Override
  public List<ColumnIdentifier> getColumns(WbConnection con, DbObject object)
  {
    return null;
  }

  @Override
  public boolean hasColumns()
  {
    return false;
  }

  @Override
  public boolean extendObjectList(WbConnection con, ObjectListDataStore result, String aCatalog, String schemaPattern, String namePattern, String[] requestedTypes)
  {
    if (!DbMetadata.typeIncluded(SqlAnywhereEvent.TYPE_NAME, requestedTypes)) return false;
    List<SqlAnywhereEvent> events = readEvents(con, schemaPattern, namePattern);
    result.addObjects(events);
    return events.size() > 0;
  }

  private List<SqlAnywhereEvent> readEvents(WbConnection dbConnection, String schema, String name)
  {
    /*
     * schedule.days_of_week
     * x01 = Sunday
     * x02 = Monday
     * x04 = Tuesday
     * x08 = Wednesday
     * x10 = Thursday
     * x20 = Friday
     * x40 = Saturday
     *
     * schedule.days_of_month
     * x01 = first day
     * x02 = second day
     * x40000000 = 31st day
     * x80000000 = last day of month
     */
    String query =
      """
      select db_name() as database_name,
             u.user_name,
             evt.event_name,
             evt.enabled,
             evt.remarks,
             evt.condition,
             evt.remarks,
             typ.name as event_type,
             evt.source,
             sch.sched_name,
             sch.recurring,
             sch.start_date,
             sch.start_time,
             sch.stop_time,
             sch.days_of_week,
             sch.days_of_month,
             sch.interval_units,
             sch.interval_amt
      from sys.sysevent evt
        join sys.sysuser u on u.user_id = evt.creator
        left join sys.syseventtype typ on typ.event_type_id = evt.event_type_id
        left join sys.sysschedule sch on sch.event_id = evt.event_id
      """;

    long start = System.currentTimeMillis();
    boolean whereAdded = false;
    if (StringUtil.isNotBlank(schema))
    {
      query += "where u.user_name like " + SqlUtil.quoteLiteral(schema);
      whereAdded = true;
    }

    if (StringUtil.isNotBlank(name))
    {
      if (whereAdded)
      {
        query += "\n  and ";
      }
      else
      {
        query += "where ";
      }
      query += "evt.event_name like " + SqlUtil.quoteLiteral(schema);
    }

    query += "\norder by u.user_name, evt.event_name";
    final CallerInfo ci = new CallerInfo(){};

    List<SqlAnywhereEvent> events = new ArrayList<>();

    LogMgr.logMetadataSql(ci, "database events", query);
    Statement stmt = null;
    ResultSet rs = null;
    try
    {
      stmt = dbConnection.createStatementForQuery();
      rs = stmt.executeQuery(query);
      while (rs.next())
      {
        SqlAnywhereEvent evt = new SqlAnywhereEvent();
        evt.setCatalog(rs.getString("database_name"));
        evt.setSchema(rs.getString("user_name"));
        evt.setName(rs.getString("event_name"));
        evt.setEnabled("Y".equalsIgnoreCase(rs.getString("enabled")));
        evt.setComment(rs.getString("remarks"));
        evt.setCondition(rs.getString("condition"));
        evt.setEventType(rs.getString("event_type"));
        evt.setHandler(rs.getString("source"));
        evt.setComment(rs.getString("remarks"));
        evt.setScheduleName(rs.getString("sched_name"));
        evt.setScheduleStartDate(toLocalDate(rs.getDate("start_date")));
        evt.setScheduleStartTime(toLocalTime(rs.getTime("start_time")));
        evt.setScheduleEndTime(toLocalTime(rs.getTime("stop_time")));
        int daysOfWeek = rs.getInt("days_of_week");
        if (!rs.wasNull())
        {
          evt.setDaysOfWeek(daysOfWeek);
        }
        int daysOfMonth = rs.getInt("days_of_month");
        if (!rs.wasNull())
        {
          evt.setDaysOfMonth(daysOfMonth);
        }
        evt.setIntervalUnits(rs.getString("interval_units"));
        int intAmount = rs.getInt("interval_amt");
        if (!rs.wasNull())
        {
          evt.setIntervalAmount(intAmount);
        }
        events.add(evt);
      }
      long duration = System.currentTimeMillis() - start;
      LogMgr.logInfo(ci, "Retrieving " + events.size() + " events took " + duration + "ms");
    }
    catch (SQLException e)
    {
      LogMgr.logMetadataError(ci, e, "database events", query);
    }
    finally
    {
      JdbcUtils.closeAll(rs, stmt);
    }
    return events;
  }

  private LocalDate toLocalDate(java.sql.Date date)
  {
    if (date == null) return null;
    return date.toLocalDate();
  }

  private LocalTime toLocalTime(java.sql.Time time)
  {
    if (time == null) return null;
    return time.toLocalTime();
  }

}
