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


import java.util.Collection;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ObjectListDataStoreTest
{

  @Test
  public void testGetTableIdentifier()
  {
    ObjectListDataStore ds = new ObjectListDataStore();
    int row = ds.addRow();
    ds.setObjectName(row, "PERSON");
    ds.setType(row, "TABLE");
    ds.setCatalog(row, "MY_CAT");
    ds.setSchema(row, "PUBLIC");
    ds.setRemarks(row, "The heroes");
    TableIdentifier tbl = ds.getTableIdentifier(row);
    assertEquals("PERSON", tbl.getTableName());
    assertEquals("PUBLIC", tbl.getSchema());
    assertEquals("MY_CAT", tbl.getCatalog());
    assertEquals("TABLE", tbl.getType());
    assertEquals("The heroes", tbl.getComment());
  }

  @Test
  public void testGetSchemasAndCatalogs()
  {
    ObjectListDataStore ds = new ObjectListDataStore();
    int row = ds.addRow();
    ds.setObjectName(row, "T1");
    ds.setType(row, "TABLE");
    ds.setCatalog(row, "CAT1");
    ds.setSchema(row, "SCHEMA1");

    row = ds.addRow();
    ds.setObjectName(row, "T2");
    ds.setType(row, "TABLE");
    ds.setCatalog(row, "CAT2");
    ds.setSchema(row, "SCHEMA1");

    row = ds.addRow();
    ds.setObjectName(row, "T3");
    ds.setType(row, "TABLE");
    ds.setCatalog(row, "CAT3");
    ds.setSchema(row, "SCHEMA2");

    Collection<String> schemas = ds.getAllSchemas();
    assertEquals(2, schemas.size());
    assertTrue(schemas.containsAll(List.of("SCHEMA1", "SCHEMA2")));

    Collection<String> catalogs = ds.getAllCatalogs();
    assertEquals(3, catalogs.size());
    assertTrue(catalogs.containsAll(List.of("CAT1", "CAT2", "CAT3")));
  }
}
