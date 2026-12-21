@echo off

setlocal

set JAVA_BINPATH=

rem Note: no ( ) blocks here. A folder name with parentheses, e.g. "sqlworkbench (1)",
rem would end the block too early and the script would fail.
if exist "%~dp0jre\bin\java.exe" goto local_jre
if exist "%WORKBENCH_JDK%\bin\java.exe" goto workbench_jdk
if exist "%JAVA_HOME%\jre\bin\java.exe" goto java_home_jre
if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_BINPATH=%JAVA_HOME%\bin\"
goto java_found

:local_jre
set "JAVA_BINPATH=%~dp0jre\bin\"
goto java_found

:workbench_jdk
set "JAVA_BINPATH=%WORKBENCH_JDK%\bin\"
goto java_found

:java_home_jre
set "JAVA_BINPATH=%JAVA_HOME%\jre\bin\"

:java_found
set "wbdir=%~dp0"

set "cp=%wbdir%sqlworkbench.jar;%wbdir%\ext\*"

if "%1"=="console" goto console_mode

:gui
start "SQL Workbench/J" "%JAVA_BINPATH%javaw.exe" %WB_JAVA_OPTIONS% ^
      --add-opens java.desktop/com.sun.java.swing.plaf.windows=ALL-UNNAMED ^
      --add-opens java.desktop/com.sun.java.swing.plaf.motif=ALL-UNNAMED ^
      --add-opens java.desktop/com.sun.java.swing.plaf.gtk=ALL-UNNAMED ^
      -Dvisualvm.display.name=SQLWorkbench/J ^
      -Dsun.java2d.noddraw=true ^
      -cp "%cp%" workbench.WbStarter %*
goto :eof

:console_mode
title SQL Workbench/J

"%JAVA_BINPATH%java.exe" -Dvisualvm.display.name=SQLWorkbench/J ^
                         -cp "%cp%" workbench.console.SQLConsole %*
