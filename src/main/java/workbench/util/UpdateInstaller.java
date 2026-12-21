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

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.management.ManagementFactory;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.jar.Attributes;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import workbench.resource.ForkInfo;

/**
 * Downloads a new version from the releases of the repository and installs it.
 * <br/>
 * The steps are:
 * <ol>
 *  <li>{@link #download} the zip file of the release (the size and the checksum are checked)</li>
 *  <li>{@link #extract} it into a temporary folder</li>
 *  <li>{@link #installOnExit} starts a helper process when the program ends. The helper copies the files over
 *      the installed program ({@link UpdateApplier}) and starts the program again.</li>
 * </ol>
 * Nothing is changed in the installation folder before the program has ended.
 * The settings and the connections are not part of the installation folder, so they are kept.
 */
public class UpdateInstaller
{
  /** A system property that replaces the address of the release information (only used for tests). */
  public static final String PROP_API_URL = "workbench.update.api";

  private static final String DOWNLOAD_PREFIX = ForkInfo.REPOSITORY_URL + "/releases/download/";
  private static final String MAIN_JAR = "sqlworkbench.jar";
  private static final long MAX_EXTRACTED_SIZE = 2L * 1024 * 1024 * 1024;

  /**
   * Gets told about the progress and can stop the download.
   */
  public interface Progress
  {
    void update(long bytesRead, long totalBytes);
    boolean isCancelled();
  }

  /**
   * Checks if the address is a file of a release of this repository. Nothing else is downloaded and installed.
   * (When the tests replace the address of the release information, the address is not checked.)
   */
  public static boolean isTrustedUrl(String url)
  {
    if (url == null) return false;
    if (System.getProperty(PROP_API_URL) != null) return url.startsWith("http");
    return url.startsWith(DOWNLOAD_PREFIX) && !url.contains("..");
  }

  /**
   * The folder of the installed program, or null if the program does not run from its jar file in a
   * folder that has the libraries (e.g. when it was started from an IDE).
   */
  public static Path findInstallDir()
  {
    try
    {
      Path jar = Path.of(UpdateInstaller.class.getProtectionDomain().getCodeSource().getLocation().toURI());
      if (!Files.isRegularFile(jar)) return null;
      if (!MAIN_JAR.equalsIgnoreCase(jar.getFileName().toString())) return null;
      Path dir = jar.toAbsolutePath().getParent();
      if (dir == null || !Files.isDirectory(dir.resolve("lib"))) return null;
      if (!Files.isWritable(dir) || !Files.isWritable(jar)) return null;
      return dir;
    }
    catch (Exception e)
    {
      return null;
    }
  }

  /**
   * Checks if the program can replace itself. If not, the user has to download the new version.
   */
  public static boolean canInstall()
  {
    return findInstallDir() != null;
  }

  /**
   * Downloads the file. If the download is stopped or does not match the expected size or checksum,
   * the file is deleted and an exception is thrown.
   *
   * @param url          the address of the file
   * @param expectedSize the expected size in bytes, or a value &lt;= 0 if not known
   * @param sha256       the expected SHA-256 checksum (hex), or null if not known
   * @param target       the file that is written
   * @param progress     gets told about the progress (may be null)
   *
   * @return true if the file was downloaded, false if the user stopped the download
   */
  public boolean download(String url, long expectedSize, String sha256, Path target, Progress progress)
    throws IOException, InterruptedException
  {
    HttpClient client = HttpClient.newBuilder()
      .followRedirects(HttpClient.Redirect.NORMAL)
      .connectTimeout(Duration.ofSeconds(20))
      .build();

    // GitHub requires a User-Agent. Nothing about the user or the computer is sent.
    HttpRequest request = HttpRequest.newBuilder(URI.create(url))
      .header("User-Agent", "SQLWorkbench-J-UpdateCheck/" + (ForkInfo.hasVersion() ? ForkInfo.getVersion() : "dev"))
      .GET()
      .build();

    HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
    if (response.statusCode() != 200)
    {
      response.body().close();
      throw new IOException("HTTP " + response.statusCode());
    }

    long total = expectedSize > 0 ? expectedSize : response.headers().firstValueAsLong("Content-Length").orElse(-1);
    MessageDigest digest = newDigest();
    long read = 0;
    boolean done = false;
    try (InputStream in = response.body(); OutputStream out = Files.newOutputStream(target))
    {
      byte[] buffer = new byte[64 * 1024];
      int len;
      while ((len = in.read(buffer)) != -1)
      {
        if (progress != null && progress.isCancelled()) return false;
        out.write(buffer, 0, len);
        digest.update(buffer, 0, len);
        read += len;
        if (progress != null) progress.update(read, total);
      }
      done = true;
    }
    finally
    {
      if (!done) Files.deleteIfExists(target);
    }

    if (expectedSize > 0 && read != expectedSize)
    {
      Files.deleteIfExists(target);
      throw new IOException("The size of the download (" + read + ") is not the expected size (" + expectedSize + ")");
    }
    if (sha256 != null && !sha256.equalsIgnoreCase(toHex(digest.digest())))
    {
      Files.deleteIfExists(target);
      throw new IOException("The checksum of the download is not correct");
    }
    if (progress != null) progress.update(read, read);
    return true;
  }

  private static MessageDigest newDigest()
    throws IOException
  {
    try
    {
      return MessageDigest.getInstance("SHA-256");
    }
    catch (Exception e)
    {
      throw new IOException(e);
    }
  }

  private static String toHex(byte[] bytes)
  {
    StringBuilder sb = new StringBuilder(bytes.length * 2);
    for (byte b : bytes)
    {
      sb.append(String.format("%02x", b));
    }
    return sb.toString();
  }

  /**
   * Extracts the zip file.
   * <br/>
   * The package has one folder (sqlworkbench-X.Y.Z) that contains sqlworkbench.jar and the other files.
   *
   * @return the folder that contains sqlworkbench.jar
   */
  public Path extract(Path zip, Path targetDir)
    throws IOException
  {
    Files.createDirectories(targetDir);
    Path root = targetDir.toAbsolutePath().normalize();
    long total = 0;
    Set<String> topLevel = new HashSet<>();
    boolean jarFound = false;

    try (ZipInputStream in = new ZipInputStream(Files.newInputStream(zip)))
    {
      ZipEntry entry;
      byte[] buffer = new byte[64 * 1024];
      while ((entry = in.getNextEntry()) != null)
      {
        String name = entry.getName().replace('\\', '/');
        Path file = root.resolve(name).normalize();
        // a file name like ../../x must not leave the folder
        if (!file.startsWith(root))
        {
          throw new IOException("Invalid file name in the package: " + entry.getName());
        }

        int slash = name.indexOf('/');
        topLevel.add(slash > 0 ? name.substring(0, slash) : "");
        if (name.equals(MAIN_JAR) || (name.endsWith("/" + MAIN_JAR) && name.indexOf('/') == name.lastIndexOf('/')))
        {
          jarFound = true;
        }

        if (entry.isDirectory())
        {
          Files.createDirectories(file);
          continue;
        }
        Files.createDirectories(file.getParent());
        try (OutputStream out = Files.newOutputStream(file))
        {
          int len;
          while ((len = in.read(buffer)) != -1)
          {
            total += len;
            if (total > MAX_EXTRACTED_SIZE)
            {
              throw new IOException("The package is too big");
            }
            out.write(buffer, 0, len);
          }
        }
      }
    }

    if (!jarFound)
    {
      throw new IOException("The package does not contain " + MAIN_JAR);
    }
    if (topLevel.size() == 1 && !topLevel.contains(""))
    {
      Path inner = root.resolve(topLevel.iterator().next());
      if (Files.isRegularFile(inner.resolve(MAIN_JAR))) return inner;
    }
    return root;
  }

  /**
   * Prepares the installation: when the program ends, a helper process (it runs from a small jar file of its own,
   * because the installed one is replaced) copies the new files and starts the program again.
   * <br/>
   * The helper is only started when the Java runtime ends, so nothing happens if the program is not closed.
   *
   * @param newFiles      the folder that contains the new version (from {@link #extract})
   * @param installDir    the folder of the installed program
   * @param programArgs   the arguments the program was started with
   * @param errorMessage  the message for the user if the files could not be copied
   * @param workDir       a folder for the backup and the log file
   */
  public void installOnExit(Path newFiles, Path installDir, String[] programArgs, String errorMessage, Path workDir)
    throws IOException
  {
    Path updaterJar = workDir.resolve("updater.jar");
    Files.createDirectories(workDir);
    createUpdaterJar(updaterJar);

    List<String> helper = buildHelperCommand(updaterJar, ProcessHandle.current().pid(), newFiles, installDir,
                                             workDir.resolve("backup"), workDir.resolve("update.log"), errorMessage,
                                             buildStartCommand(installDir, programArgs));

    Runtime.getRuntime().addShutdownHook(new Thread(() ->
    {
      try
      {
        ProcessBuilder pb = new ProcessBuilder(helper);
        pb.redirectErrorStream(true);
        pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);
        pb.start();
      }
      catch (Throwable th)
      {
        // the program is ending, there is nobody to tell
      }
    }, "UpdateInstaller"));
  }

  /**
   * Writes a small jar file that only has the helper. It can not be run from the installed jar file, because
   * that file is replaced by the helper.
   */
  static void createUpdaterJar(Path target)
    throws IOException
  {
    String resource = UpdateApplier.class.getName().replace('.', '/') + ".class";
    Manifest manifest = new Manifest();
    manifest.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
    try (InputStream in = UpdateApplier.class.getClassLoader().getResourceAsStream(resource);
         JarOutputStream out = new JarOutputStream(Files.newOutputStream(target), manifest))
    {
      if (in == null) throw new IOException("Could not find " + resource);
      out.putNextEntry(new ZipEntry(resource));
      in.transferTo(out);
      out.closeEntry();
    }
  }

  static List<String> buildHelperCommand(Path updaterJar, long pid, Path newFiles, Path installDir, Path backup, Path log, String errorMessage, List<String> startCommand)
  {
    List<String> cmd = new ArrayList<>();
    cmd.add(javaCommand(true));
    cmd.add("-cp");
    cmd.add(updaterJar.toString());
    cmd.add(UpdateApplier.class.getName());
    cmd.add(Long.toString(pid));
    cmd.add(newFiles.toString());
    cmd.add(installDir.toString());
    cmd.add(backup.toString());
    cmd.add(log.toString());
    cmd.add(errorMessage == null ? "" : errorMessage);
    cmd.add("--");
    cmd.addAll(startCommand);
    return cmd;
  }

  /**
   * The command that starts the program like it was started now: the same Java, the same options and arguments.
   */
  static List<String> buildStartCommand(Path installDir, String[] programArgs)
  {
    List<String> cmd = new ArrayList<>();
    cmd.add(javaCommand(false));
    for (String option : ManagementFactory.getRuntimeMXBean().getInputArguments())
    {
      String lower = option.toLowerCase();
      if (lower.startsWith("-agentlib") || lower.startsWith("-javaagent") || lower.startsWith("-xrunjdwp")) continue;
      cmd.add(option);
    }

    String command = System.getProperty("sun.java.command", "");
    String first = command.split(" ")[0];
    if (first.toLowerCase().endsWith(".jar") || first.isEmpty())
    {
      cmd.add("-jar");
      cmd.add(installDir.resolve(MAIN_JAR).toString());
    }
    else
    {
      // started with the class name, e.g. by sqlworkbench.cmd: the class path stays as it is
      cmd.add("-cp");
      cmd.add(System.getProperty("java.class.path"));
      cmd.add(first);
    }
    if (programArgs != null)
    {
      for (String arg : programArgs)
      {
        cmd.add(arg);
      }
    }
    return cmd;
  }

  /**
   * The Java that runs the program (on Windows the variant without a console window for the helper).
   */
  static String javaCommand(boolean forHelper)
  {
    String current = ProcessHandle.current().info().command().orElse(null);
    Path java = current != null ? Path.of(current) : Path.of(System.getProperty("java.home"), "bin", "java");
    if (forHelper)
    {
      Path javaw = java.resolveSibling(java.getFileName().toString().replace("java.exe", "javaw.exe"));
      if (Files.isExecutable(javaw)) return javaw.toString();
    }
    return java.toString();
  }
}
