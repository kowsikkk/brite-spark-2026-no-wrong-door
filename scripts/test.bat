@echo off
setlocal
cd /d "%~dp0\.."

if not exist bin mkdir bin

echo Compiling sources and tests...
powershell -NoProfile -Command "$paths = Get-ChildItem -Recurse -Filter *.java src, test | ForEach-Object { '\"' + ($_.FullName -replace '\\', '/') + '\"' }; [System.IO.File]::WriteAllLines('sources_test.txt', $paths, [System.Text.UTF8Encoding]::new($false))"

javac -encoding UTF-8 -d bin @"sources_test.txt"
set COMPILE_STATUS=%ERRORLEVEL%
if exist sources_test.txt del sources_test.txt

if %COMPILE_STATUS% neq 0 (
    echo Test compilation failed with error %COMPILE_STATUS%
    exit /b %COMPILE_STATUS%
)

echo.
echo Running automated test suite...
java -cp bin nowrongdoor.test.TestRunner
set TEST_STATUS=%ERRORLEVEL%

exit /b %TEST_STATUS%
