@echo off
setlocal
cd /d "%~dp0"

set "JAVAC=javac"
set "JAVA=java"
if defined JAVA_HOME (
    set "JAVAC=%JAVA_HOME%\bin\javac.exe"
    set "JAVA=%JAVA_HOME%\bin\java.exe"
)

if not exist "build\classes" mkdir "build\classes"
if not exist "build\test-classes" mkdir "build\test-classes"

"%JAVAC%" -encoding UTF-8 -sourcepath "src\main\java" -d "build\classes" "src\main\java\edu\sustech\xiangqi\Main.java"
if errorlevel 1 exit /b 1

"%JAVAC%" -encoding UTF-8 -cp "build\classes" -sourcepath "src\test\java" -d "build\test-classes" "src\test\java\edu\sustech\xiangqi\SelfCheck.java"
if errorlevel 1 exit /b 1

"%JAVA%" -Dfile.encoding=UTF-8 -cp "build\classes;build\test-classes" edu.sustech.xiangqi.SelfCheck
endlocal
