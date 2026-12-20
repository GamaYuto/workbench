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

import workbench.log.CallerInfo;
import workbench.log.LogMgr;

public class WbThread
  extends Thread
  implements Thread.UncaughtExceptionHandler
{

  public WbThread(String name)
  {
    super(name);
    this.setDaemon(true);
    this.setUncaughtExceptionHandler(this);
  }

  @Override
  public void uncaughtException(Thread thread, Throwable error)
  {
    LogMgr.logError(new CallerInfo(){}, "Thread + " + thread.getName() + " caused an exception", error);
  }

  /**
   * Implementation of sleep() without throwing an exception.
   *
   * @param time
   * @see Thread#sleep(long)
   */
  public static void sleepSilently(long time)
  {
    try
    {
      Thread.sleep(time);
    }
    catch (Throwable th)
    {
    }
  }

  public static void runWithTimeout(Thread toRun, long timeout)
  {
    toRun.start();
    try
    {
      toRun.join(timeout);
      toRun.interrupt();
    }
    catch (InterruptedException ie)
    {
      LogMgr.logWarning(new CallerInfo(){}, "Waiting was interrupted", ie);
    }
  }

  /**
   * Creates and starts a virtual thread.
   *
   * @see #createVirtual(String, Runnable)
   */
  public static Thread startVirtualThread(String name, Runnable worker)
  {
    Thread t = createVirtual(name, worker);
    t.start();
    return t;
  }

  /**
   * Create a virtual thread, but don't start it.
   *
   * @see #startVirtualThread(String, Runnable)
   */
  public static Thread createVirtual(String name, Runnable worker)
  {
    Thread thread = Thread.ofVirtual().
      name(name).
      uncaughtExceptionHandler((Thread t, Throwable e) -> { LogMgr.logError(new CallerInfo(){}, "Thread + " + t.getName() + " caused an exception", e); }).
      unstarted(worker);
    thread.setDaemon(true);
    return thread;
  }
}
