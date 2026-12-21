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
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Copies the files of a new version over the installed program, and starts the program again.
 * <br/>
 * This runs in its own Java process, after the program has ended (the files of a running program can not be
 * replaced on Windows). It only uses classes of the Java runtime, because it is started from a copy of the
 * program file that is in a different folder.
 * <br/>
 * If a file can not be replaced, the files that were already replaced are put back, so that the old version still works.
 *
 * @see UpdateInstaller
 */
public final class UpdateApplier
{
  /** How long to wait for the program to end (seconds). */
  static final int MAX_WAIT_FOR_EXIT = 120;

  /** How often a file that is in use is tried (every 500 ms). */
  private static final int COPY_RETRIES = 60;

  private UpdateApplier()
  {
  }

  /**
   * Arguments: pid, folder with the new files, installation folder, backup folder, log file, the text
   * of the error message (or an empty text), then "--" and the command that starts the program again.
   */
  public static void main(String[] args)
  {
    if (args.length < 8 || !"--".equals(args[6]))
    {
      System.err.println("Usage: UpdateApplier pid newFiles installDir backupDir logFile errorMessage -- command...");
      System.exit(2);
    }

    long pid = Long.parseLong(args[0]);
    Path staging = Path.of(args[1]);
    Path install = Path.of(args[2]);
    Path backup = Path.of(args[3]);
    Path logFile = Path.of(args[4]);
    String errorMessage = args[5];
    List<String> command = new ArrayList<>();
    for (int i = 7; i < args.length; i++)
    {
      command.add(args[i]);
    }

    boolean installed = false;
    try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(logFile, StandardCharsets.UTF_8)))
    {
      Consumer<String> log = (text) ->
      {
        out.println(LocalDateTime.now() + " " + text);
        out.flush();
      };

      boolean ok = false;
      if (waitForExit(pid, log))
      {
        ok = apply(staging, install, backup, log);
      }
      else
      {
        log.accept("The program did not end, the update is not installed.");
      }

      // the program is started again in any case: with the new version, or with the old one if something failed
      start(command, install, log);

      installed = ok;
      if (!ok)
      {
        showError(errorMessage, logFile);
      }
    }
    catch (Throwable th)
    {
      th.printStackTrace();
      System.exit(1);
    }

    // the log is closed now. If everything worked, the temporary files are not needed any more
    // (the jar file of this helper is still in use and stays, it is small).
    Path workDir = logFile.toAbsolutePath().getParent();
    if (installed && workDir != null && workDir.getFileName().toString().contains("update-"))
    {
      deleteQuietly(workDir);
    }
  }

  private static boolean waitForExit(long pid, Consumer<String> log)
  {
    Optional<ProcessHandle> handle = ProcessHandle.of(pid);
    if (handle.isEmpty() || !handle.get().isAlive()) return true;
    try
    {
      log.accept("Waiting for process " + pid + " to end");
      handle.get().onExit().get(MAX_WAIT_FOR_EXIT, TimeUnit.SECONDS);
      return true;
    }
    catch (Exception e)
    {
      return !handle.get().isAlive();
    }
  }

  /**
   * Copies all files of the new version into the installation folder.
   * <br/>
   * Files that are identical are not touched. Before a file is replaced, the old one is copied to the backup folder.
   * If anything goes wrong, all files that were already replaced are restored.
   *
   * @return true if all files were copied
   */
  public static boolean apply(Path staging, Path install, Path backup, Consumer<String> log)
  {
    List<Path> replaced = new ArrayList<>();
    List<Path> created = new ArrayList<>();
    try
    {
      List<Path> files;
      try (Stream<Path> walk = Files.walk(staging))
      {
        files = walk.filter(Files::isRegularFile).sorted().toList();
      }
      log.accept("Installing " + files.size() + " files into " + install);

      for (Path source : files)
      {
        Path relative = staging.relativize(source);
        Path target = install.resolve(relative.toString());

        if (Files.exists(target))
        {
          if (Files.size(target) == Files.size(source) && Files.mismatch(target, source) == -1)
          {
            continue;
          }
          Path saved = backup.resolve(relative.toString());
          Files.createDirectories(saved.getParent());
          Files.copy(target, saved, StandardCopyOption.REPLACE_EXISTING);
          replaced.add(relative);
        }
        else
        {
          created.add(relative);
        }
        copyWithRetry(source, target);
        log.accept("Copied " + relative);
      }
      return true;
    }
    catch (Throwable th)
    {
      log.accept("Installing failed: " + th);
      rollback(install, backup, replaced, created, log);
      return false;
    }
  }

  private static void rollback(Path install, Path backup, List<Path> replaced, List<Path> created, Consumer<String> log)
  {
    for (Path relative : replaced)
    {
      try
      {
        copyWithRetry(backup.resolve(relative.toString()), install.resolve(relative.toString()));
        log.accept("Restored " + relative);
      }
      catch (Throwable th)
      {
        log.accept("Could not restore " + relative + ": " + th);
      }
    }
    for (Path relative : created)
    {
      try
      {
        Files.deleteIfExists(install.resolve(relative.toString()));
      }
      catch (Throwable th)
      {
        log.accept("Could not remove " + relative + ": " + th);
      }
    }
  }

  /**
   * Copies a file. It is first written under a temporary name and then renamed, so that a file is never
   * only half written. A file that is still in use (virus scanner, indexer) is tried again for some seconds.
   */
  private static void copyWithRetry(Path source, Path target)
    throws IOException
  {
    Files.createDirectories(target.getParent());
    Path temp = target.resolveSibling(target.getFileName() + ".update-tmp");
    IOException last = null;
    for (int i = 0; i < COPY_RETRIES; i++)
    {
      try
      {
        Files.copy(source, temp, StandardCopyOption.REPLACE_EXISTING);
        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        return;
      }
      catch (IOException io)
      {
        last = io;
        try
        {
          Thread.sleep(500);
        }
        catch (InterruptedException ie)
        {
          Thread.currentThread().interrupt();
          break;
        }
      }
    }
    try
    {
      Files.deleteIfExists(temp);
    }
    catch (IOException ignore)
    {
      // nothing more to do
    }
    throw last != null ? last : new IOException("Could not copy " + source);
  }

  private static void start(List<String> command, Path workDir, Consumer<String> log)
  {
    try
    {
      log.accept("Starting: " + String.join(" ", command));
      ProcessBuilder pb = new ProcessBuilder(command);
      pb.directory(workDir.toFile());
      pb.redirectErrorStream(true);
      pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);
      pb.start();
    }
    catch (Throwable th)
    {
      log.accept("Could not start the program: " + th);
    }
  }

  private static void showError(String message, Path logFile)
  {
    if (message == null || message.isEmpty()) return;
    try
    {
      javax.swing.JOptionPane.showMessageDialog(null, message + "\n" + logFile, "SQL Workbench/J", javax.swing.JOptionPane.WARNING_MESSAGE);
    }
    catch (Throwable th)
    {
      // headless or no display: the message is in the log file
    }
  }

  static void deleteQuietly(Path dir)
  {
    try (Stream<Path> walk = Files.walk(dir))
    {
      walk.sorted(Comparator.reverseOrder()).forEach(p ->
      {
        try
        {
          Files.deleteIfExists(p);
        }
        catch (IOException ignore)
        {
          // leftover files in the temp folder are not a problem
        }
      });
    }
    catch (IOException | RuntimeException ignore)
    {
      // see above
    }
  }
}
