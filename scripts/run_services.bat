@echo off
setlocal
cd /d "%~dp0\.."

set BENEFITS_FAILURE_RATE=0.40

echo Starting mock services (Day 2: Benefits Register failure rate set to 40%%)...
start "REST Service (8081)" py services/rest_service.py --port 8081
start "XML Service (8082)" py services/xml_service.py --port 8082 --failure-rate 0.40

echo.
echo   REST Service: http://127.0.0.1:8081/residents?page=1
echo   XML Service:  http://127.0.0.1:8082/records (failure rate 40%%)
echo.
