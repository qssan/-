@echo off
setlocal
cd /d "%~dp0"

set "JAVAC=javac"
set "JAVA=java"
if defined JAVA_HOME (
    set "JAVAC=%JAVA_HOME%\bin\javac.exe"
    set "JAVA=%JAVA_HOME%\bin\java.exe"
)

echo [1/2] Compiling ...
if not exist "build\classes" mkdir "build\classes"
"%JAVAC%" -encoding UTF-8 -sourcepath "src\main\java" -d "build\classes" "src\main\java\edu\sustech\xiangqi\Main.java"
if errorlevel 1 (
    echo Compile failed.
    pause
    exit /b 1
)

echo [2/2] Starting ...
"%JAVA%" -Dfile.encoding=UTF-8 -cp "build\classes" edu.sustech.xiangqi.Main
endlocal
