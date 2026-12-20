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
package workbench.db.exporter;

import workbench.resource.Settings;

/**
 * An ExportWriter to create Apache Parquet files.
 *
 * The file is written by DuckDB, see {@link ParquetRowDataConverter}.
 * The output file is created by the converter, so this writer manages the output itself.
 */
public class ParquetExportWriter
  extends ExportWriter
{
  public static final String PROP_COMPRESSION = "workbench.export.parquet.compression";

  public ParquetExportWriter(DataExporter exp)
  {
    super(exp);
  }

  @Override
  public RowDataConverter createConverter()
  {
    return new ParquetRowDataConverter();
  }

  @Override
  public void configureConverter()
  {
    super.configureConverter();
    ParquetRowDataConverter parquet = (ParquetRowDataConverter)converter;
    parquet.setCompression(Settings.getInstance().getProperty(PROP_COMPRESSION, ParquetRowDataConverter.DEFAULT_COMPRESSION));
  }

  @Override
  public boolean managesOutput()
  {
    return true;
  }
}
