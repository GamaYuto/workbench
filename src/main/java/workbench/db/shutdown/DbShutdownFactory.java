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
package workbench.db.shutdown;

import workbench.db.DBID;
import workbench.db.WbConnection;

/**
 * A factory to create instances of the DbShutdownHook interface.
 *
 */
public class DbShutdownFactory
{
  /**
   * Create a DbShutdownHook for the given connection.
   * 
   * @param con the connection for which to create the shutdown hook
   * @return null if not shutdown processing is necessary, an approriate instance otherwise
   */
  public static DbShutdownHook getShutdownHook(WbConnection con)
  {
    switch (DBID.fromConnection(con))
    {
      case HSQLDB:
        return new HsqlShutdownHook();
      case Derby:
        return new DerbyShutdownHook();
    }
    return null;
  }
}
