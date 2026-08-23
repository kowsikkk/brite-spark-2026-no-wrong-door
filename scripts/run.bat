@echo off
setlocal
cd /d "%~dp0\.."

if not exist bin\nowrongdoor\Main.class (
    echo Building project first...
    call scripts\build.bat
    if %ERRORLEVEL% neq 0 exit /b %ERRORLEVEL%
)

echo Starting No Wrong Door Unified Gateway on port 8080...
java -cp bin nowrongdoor.Main %*
