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
package workbench.db;

import workbench.dbms.oracle.OracleErrorInformationReader;

import workbench.sql.ErrorDescriptor;

/**
 * An interface for reading extended error information from the database.
 *
 * This should be implemented for any database that can return additional
 * error information after running DDL statements.
 *
 * Currently only implemented for Oracle to retrieve detailed error messages
 * after a CREATE PROCEDURE or similar statement.
 *
 * @see OracleErrorInformationReader
 */
public interface ErrorInformationReader
{
  ErrorDescriptor getErrorInfo(String originalSql, String schema, String object, String type, boolean formatMessage);
}
