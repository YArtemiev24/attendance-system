@echo off
setlocal EnableExtensions EnableDelayedExpansion
cd /d "%~dp0"

rem Build and run without Maven. Requires JDK 17+.
rem Comments stay ASCII: a UTF-8 Cyrillic line is parsed in the OEM code page
rem and can be executed as a command before chcp 65001 takes effect.

set "JAVAC="
set "BESTVER=0"

if defined JAVA_HOME call :consider "%JAVA_HOME%\bin\javac.exe"
for /f "delims=" %%J in ('where javac 2^>nul') do call :consider "%%J"
for /d %%D in ("%USERPROFILE%\.jdks\*") do call :consider "%%~D\bin\javac.exe"
for /d %%D in ("%LOCALAPPDATA%\Programs\Java\*") do call :consider "%%~D\bin\javac.exe"
for /d %%D in ("%LOCALAPPDATA%\Programs\Eclipse Adoptium\*") do call :consider "%%~D\bin\javac.exe"
for /d %%D in ("%LOCALAPPDATA%\Programs\IntelliJ IDEA*") do call :consider "%%~D\jbr\bin\javac.exe"
for /d %%D in ("C:\Program Files\Java\*") do call :consider "%%~D\bin\javac.exe"
for /d %%D in ("C:\Program Files\Eclipse Adoptium\*") do call :consider "%%~D\bin\javac.exe"
for /d %%D in ("C:\Program Files\Microsoft\*") do call :consider "%%~D\bin\javac.exe"
for /d %%D in ("C:\Program Files\JetBrains\*") do call :consider "%%~D\jbr\bin\javac.exe"

if not defined JAVAC (
    echo JDK 17+ not found. Install a JDK or set JAVA_HOME to its folder.
    pause
    exit /b 1
)

for %%I in ("!JAVAC!") do set "JAVA=%%~dpIjava.exe"

if exist build\classes rmdir /s /q build\classes
mkdir build\classes
if errorlevel 1 (
    echo Failed to create build\classes
    pause
    exit /b 1
)

dir /s /b src\main\java\*.java > build\sources.txt
"!JAVAC!" -encoding UTF-8 -d build\classes @build\sources.txt
if errorlevel 1 (
    echo.
    echo Compile failed. Compiler: !JAVAC!
    pause
    exit /b 1
)

"!JAVA!" -cp build\classes ru.attendance.Main %*
exit /b %ERRORLEVEL%

:consider
if not exist "%~1" exit /b 0
set "CAND=%~1"
set "VER="
for /f "tokens=2" %%V in ('"!CAND!" -version 2^>^&1') do if not defined VER set "VER=%%V"
for /f "tokens=1 delims=." %%M in ("!VER!") do set "MAJOR=%%M"
echo !MAJOR!| findstr /r "^[0-9][0-9]*$" >nul || exit /b 0
if !MAJOR! LSS 17 exit /b 0
if !MAJOR! GTR !BESTVER! (
    set "BESTVER=!MAJOR!"
    set "JAVAC=!CAND!"
)
exit /b 0
