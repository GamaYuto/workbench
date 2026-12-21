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
package workbench.util;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

public class UpdateInstallerTest
{
  @TempDir
  Path tmp;

  private HttpServer server;
  private byte[] served;
  private int status = 200;

  @BeforeEach
  public void startServer()
    throws IOException
  {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/package.zip", exchange ->
    {
      byte[] data = served == null ? new byte[0] : served;
      exchange.sendResponseHeaders(status, data.length == 0 ? -1 : data.length);
      if (data.length > 0)
      {
        try (OutputStream out = exchange.getResponseBody())
        {
          out.write(data);
        }
      }
      exchange.close();
    });
    server.start();
  }

  @AfterEach
  public void stopServer()
  {
    server.stop(0);
  }

  private String url()
  {
    return "http://127.0.0.1:" + server.getAddress().getPort() + "/package.zip";
  }

  private static byte[] zip(String... namesAndContent)
    throws IOException
  {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ZipOutputStream out = new ZipOutputStream(bytes))
    {
      for (int i = 0; i < namesAndContent.length; i += 2)
      {
        out.putNextEntry(new ZipEntry(namesAndContent[i]));
        out.write(namesAndContent[i + 1].getBytes(StandardCharsets.UTF_8));
        out.closeEntry();
      }
    }
    return bytes.toByteArray();
  }

  private static String sha256(byte[] data)
    throws Exception
  {
    StringBuilder sb = new StringBuilder();
    for (byte b : MessageDigest.getInstance("SHA-256").digest(data))
    {
      sb.append(String.format("%02x", b));
    }
    return sb.toString();
  }

  @Test
  public void testTrustedUrl()
  {
    assertTrue(UpdateInstaller.isTrustedUrl("https://github.com/JNACHO2001/workbench/releases/download/v1.2.3/sqlworkbench-1_2_3.zip"));
    assertFalse(UpdateInstaller.isTrustedUrl(null));
    assertFalse(UpdateInstaller.isTrustedUrl("http://github.com/JNACHO2001/workbench/releases/download/v1.2.3/a.zip"));
    assertFalse(UpdateInstaller.isTrustedUrl("https://github.com/other/workbench/releases/download/v1.2.3/a.zip"));
    assertFalse(UpdateInstaller.isTrustedUrl("https://evil.example.com/JNACHO2001/workbench/releases/download/a.zip"));
    assertFalse(UpdateInstaller.isTrustedUrl("https://github.com/JNACHO2001/workbench/releases/download/../../x.zip"));
  }

  @Test
  public void testDownload()
    throws Exception
  {
    served = zip("sqlworkbench.jar", "jar");
    Path target = tmp.resolve("download.zip");
    AtomicLong last = new AtomicLong();
    boolean done = new UpdateInstaller().download(url(), served.length, sha256(served), target, new UpdateInstaller.Progress()
    {
      @Override
      public void update(long bytesRead, long totalBytes)
      {
        last.set(bytesRead);
        assertEquals(served.length, totalBytes);
      }

      @Override
      public boolean isCancelled()
      {
        return false;
      }
    });
    assertTrue(done);
    assertArrayEquals(served, Files.readAllBytes(target));
    assertEquals(served.length, last.get());
  }

  @Test
  public void testDownloadWithWrongSize()
    throws Exception
  {
    served = zip("sqlworkbench.jar", "jar");
    Path target = tmp.resolve("download.zip");
    assertThrows(IOException.class, () -> new UpdateInstaller().download(url(), served.length + 5, null, target, null));
    assertFalse(Files.exists(target));
  }

  @Test
  public void testDownloadWithWrongChecksum()
    throws Exception
  {
    served = zip("sqlworkbench.jar", "jar");
    Path target = tmp.resolve("download.zip");
    String wrong = sha256(zip("sqlworkbench.jar", "something else"));
    assertThrows(IOException.class, () -> new UpdateInstaller().download(url(), served.length, wrong, target, null));
    assertFalse(Files.exists(target));
  }

  @Test
  public void testDownloadError()
    throws Exception
  {
    served = new byte[0];
    status = 404;
    Path target = tmp.resolve("download.zip");
    assertThrows(IOException.class, () -> new UpdateInstaller().download(url(), -1, null, target, null));
    assertFalse(Files.exists(target));
  }

  @Test
  public void testDownloadCancelled()
    throws Exception
  {
    served = new byte[500_000];
    Path target = tmp.resolve("download.zip");
    boolean done = new UpdateInstaller().download(url(), served.length, null, target, new UpdateInstaller.Progress()
    {
      @Override
      public void update(long bytesRead, long totalBytes)
      {
      }

      @Override
      public boolean isCancelled()
      {
        return true;
      }
    });
    assertFalse(done);
    assertFalse(Files.exists(target));
  }

  @Test
  public void testExtractPackageWithFolder()
    throws Exception
  {
    Path zip = tmp.resolve("p.zip");
    Files.write(zip, zip("sqlworkbench-1.2.3/", "", "sqlworkbench-1.2.3/sqlworkbench.jar", "jar", "sqlworkbench-1.2.3/lib/a.jar", "a"));
    Path dir = new UpdateInstaller().extract(zip, tmp.resolve("out"));
    assertEquals(tmp.resolve("out").resolve("sqlworkbench-1.2.3").toAbsolutePath().normalize(), dir.toAbsolutePath().normalize());
    assertEquals("jar", Files.readString(dir.resolve("sqlworkbench.jar")));
    assertEquals("a", Files.readString(dir.resolve("lib/a.jar")));
  }

  @Test
  public void testExtractPackageWithoutFolder()
    throws Exception
  {
    Path zip = tmp.resolve("p.zip");
    Files.write(zip, zip("sqlworkbench.jar", "jar", "lib/a.jar", "a"));
    Path dir = new UpdateInstaller().extract(zip, tmp.resolve("out"));
    assertEquals(tmp.resolve("out").toAbsolutePath().normalize(), dir.toAbsolutePath().normalize());
    assertTrue(Files.exists(dir.resolve("sqlworkbench.jar")));
  }

  @Test
  public void testExtractRejectsPackageWithoutProgram()
    throws Exception
  {
    Path zip = tmp.resolve("p.zip");
    Files.write(zip, zip("something/readme.txt", "x"));
    assertThrows(IOException.class, () -> new UpdateInstaller().extract(zip, tmp.resolve("out")));
  }

  @Test
  public void testExtractRejectsFilesOutsideOfTheFolder()
    throws Exception
  {
    Path zip = tmp.resolve("p.zip");
    Files.write(zip, zip("sqlworkbench.jar", "jar", "../evil.txt", "x"));
    assertThrows(IOException.class, () -> new UpdateInstaller().extract(zip, tmp.resolve("out")));
    assertFalse(Files.exists(tmp.resolve("evil.txt")));
  }

  @Test
  public void testHelperCommand()
  {
    List<String> start = List.of("java", "-jar", "x.jar", "-configDir=a b");
    List<String> cmd = UpdateInstaller.buildHelperCommand(Path.of("u.jar"), 4711, Path.of("new"), Path.of("inst"), Path.of("bak"), Path.of("log.txt"), "failed", start);
    assertEquals("-cp", cmd.get(1));
    assertEquals("u.jar", cmd.get(2));
    assertEquals(UpdateApplier.class.getName(), cmd.get(3));
    assertEquals("4711", cmd.get(4));
    int separator = cmd.indexOf("--");
    assertEquals(10, separator);
    assertEquals("failed", cmd.get(separator - 1));
    assertEquals(start, cmd.subList(separator + 1, cmd.size()));
  }

  @Test
  public void testStartCommandKeepsProgramArguments()
  {
    List<String> cmd = UpdateInstaller.buildStartCommand(Path.of("inst"), new String[] { "-configDir=C:/my dir", "-lang=es" });
    assertTrue(cmd.contains("-configDir=C:/my dir"));
    assertEquals("-lang=es", cmd.get(cmd.size() - 1));
    assertTrue(cmd.contains("-jar") || cmd.contains("-cp"));
  }
}
