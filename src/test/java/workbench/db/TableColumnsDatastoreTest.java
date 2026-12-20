/*
 * This file is part of SQL Workbench/J, http://www.sql-workbench.net
 *
 * Copyright 2002-2026 Thomas Kellerer
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at.
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * To contact the author please send an email to: support@sql-workbench.net
 *
 */
package workbench.db;

import java.sql.Types;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class TableColumnsDatastoreTest
{

  @Test
  public void testColumnData()
  {
    ColumnIdentifier identity = new ColumnIdentifier("id", Types.INTEGER);
    identity.setIsNullable(false);
    identity.setIsPkColumn(true);
    identity.setGeneratedExpression("generated always as identity", GeneratedColumnType.identity);

    ColumnIdentifier c1 = new ColumnIdentifier("c1", Types.INTEGER);
    c1.setIsNullable(false);
    c1.setGeneratedExpression("generated as (id * 100)", GeneratedColumnType.computed);

    TableColumnsDatastore ds1 = new TableColumnsDatastore(List.of(identity,c1));
    assertEquals("YES", ds1.getIsAutoincrement(0));
    assertEquals("NO", ds1.getIsComputed(0));

    assertEquals("YES", ds1.getIsComputed(1));
    assertEquals("NO", ds1.getIsAutoincrement(1));

    ColumnIdentifier autoInc = new ColumnIdentifier("id", Types.INTEGER);
    autoInc.setIsNullable(false);
    autoInc.setIsPkColumn(true);
    autoInc.setGeneratedColumnType(GeneratedColumnType.autoIncrement);

    TableColumnsDatastore ds2 = new TableColumnsDatastore(List.of(autoInc));
    assertEquals("YES", ds2.getIsAutoincrement(0));
    assertEquals("NO", ds2.getIsComputed(0));
  }

}
