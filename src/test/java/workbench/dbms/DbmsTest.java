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
package workbench.dbms;

/**
 * JUnit tag names interface for database specific tests.
 */
public interface DbmsTest
{
  // If the names are changed here, they need to be adjusted in pom.xml
  public static final String DB_TEST= "DBTest";
  public static final String POSTGRES = "Postgres";
  public static final String ORACLE = "Oracle";
  public static final String SQL_SERVER = "SQLServer";
  public static final String MYSQL = "MySQL";
  public static final String FIREBIRD = "Firebird";
  public static final String MARIADB = "MariaDB";
  public static final String DB2 = "DB2";

}
