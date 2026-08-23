@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0\.."

if not exist bin mkdir bin

echo Compiling Java sources...
powershell -NoProfile -Command "$paths = Get-ChildItem -Recurse -Filter *.java src | ForEach-Object { '\"' + ($_.FullName -replace '\\', '/') + '\"' }; [System.IO.File]::WriteAllLines('sources.txt', $paths, [System.Text.UTF8Encoding]::new($false))"

javac -encoding UTF-8 -d bin @"sources.txt"
set COMPILE_STATUS=%ERRORLEVEL%
if exist sources.txt del sources.txt

if %COMPILE_STATUS% equ 0 (
    echo Compilation successful. Classes written to bin\
) else (
    echo Compilation failed with error %COMPILE_STATUS%
)
exit /b %COMPILE_STATUS%
