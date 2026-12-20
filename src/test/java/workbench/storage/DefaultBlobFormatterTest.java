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
package workbench.storage;

import java.io.ByteArrayOutputStream;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class DefaultBlobFormatterTest
{

  @Test
  public void testGetBlobLiteral()
    throws Exception
  {
    DefaultBlobFormatter formatter = new DefaultBlobFormatter();
    ByteArrayOutputStream b = new ByteArrayOutputStream();
    b.write(255);
    b.write(0);
    b.write(16);
    b.write(15);
    byte[] blob = b.toByteArray();
    String literal = formatter.getBlobLiteral(blob);

    assertEquals("ff00100f", literal);

    formatter.setPrefix("0x");
    formatter.setSuffix(null);
    literal = formatter.getBlobLiteral(blob);
    assertEquals("0xff00100f", literal);

    formatter.setPrefix("'");
    formatter.setSuffix("'");
    literal = formatter.getBlobLiteral(blob);
    assertEquals("'ff00100f'", literal);

    formatter.setPrefix("X'");
    formatter.setSuffix("'");
    formatter.setUseUpperCase(true);
    literal = formatter.getBlobLiteral(blob);
    assertEquals("X'FF00100F'", literal);

    formatter.setUseUpperCase(true);
    formatter.setPrefix("to_lob(utl_raw.cast_to_raw('0x");
    formatter.setSuffix("'))");
    literal = formatter.getBlobLiteral(blob);
    assertEquals("to_lob(utl_raw.cast_to_raw('0xFF00100F'))", literal);

    formatter.setUseUpperCase(false);
    formatter.setPrefix(null);
    formatter.setSuffix(null);
    formatter.setLiteralType(BlobLiteralType.octal);
    literal = formatter.getBlobLiteral(blob);
    assertEquals("\\377\\000\\020\\017", literal);
  }

  @Test
  public void testUUIDEncoding()
    throws Exception
  {
    byte[] uuidBytes = new byte[]
    {
      103, (byte)172, 107, 121, 5, (byte)219, 73, (byte)131, (byte)145, 7, (byte)182, 117, 79, (byte)215, (byte)180, 87
    };
    String uuid = "67ac6b79-05db-4983-9107-b6754fd7b457";
    DefaultBlobFormatter formatter = new DefaultBlobFormatter();
    formatter.setLiteralType(BlobLiteralType.uuid);
    String literal = formatter.getBlobLiteral(uuidBytes);
    assertEquals(uuid, literal);
  }

}
