@echo off
REM UNO-Where launcher for Windows (requires JDK 17 or newer).
REM Usage: run.bat graphical version
REM run.bat --console text version
REM run.bat --test run the automated tests
REM run.bat --bench run the initial performance benchmarks
cd /d "%~dp0"

where javac >nul 2>nul
if errorlevel 1 (
echo javac was not found. Install a JDK ^(version 17 or newer^) and try again.
exit /b 1
)

echo Compiling...
if exist build rmdir /s /q build
mkdir build
dir /s /b src\*.java test\*.java > sources.txt
javac -encoding UTF-8 --release 17 -d build @sources.txt
if errorlevel 1 (
del sources.txt
exit /b 1
)
del sources.txt

if "%1"=="--test" (
java -cp build com.unor.unowhere.TestRunner
) else if "%1"=="--bench" (
java -cp build com.unor.unowhere.PerformanceBenchmark
) else (
java -cp build com.unor.unowhere.Main %*
)
