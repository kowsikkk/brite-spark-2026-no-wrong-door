@echo off
setlocal
cd /d "%~dp0\.."

set BENEFITS_FAILURE_RATE=0.15

echo Starting mock services...
start "REST Service (8081)" py services/rest_service.py --port 8081
start "XML Service (8082)" py services/xml_service.py --port 8082

echo.
echo   REST Service: http://127.0.0.1:8081/residents?page=1
echo   XML Service:  http://127.0.0.1:8082/records
echo.
