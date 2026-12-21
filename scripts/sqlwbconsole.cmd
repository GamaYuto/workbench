@echo off

title SQL Workbench/J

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

set "cp=%wbdir%sqlworkbench.jar"
set "cp=%cp%;%wbdir%\ext\*"

"%JAVA_BINPATH%java.exe" --enable-native-access=ALL-UNNAMED --add-opens java.base/java.lang=ALL-UNNAMED ^
                         -Dvisualvm.display.name=SQLWorkbench/J %WB_JAVA_OPTIONS% ^
                         -Xmx512m -cp "%cp%" workbench.console.SQLConsole %*


