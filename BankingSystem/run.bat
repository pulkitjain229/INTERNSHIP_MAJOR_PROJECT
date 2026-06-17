@echo off
setlocal

rem Resolve script directory
set SCRIPT_DIR=%~dp0

rem Prefer local Maven installation if present
if exist "%SCRIPT_DIR%apache-maven-3.9.10\bin\mvn.cmd" (
    set MVN="%SCRIPT_DIR%apache-maven-3.9.10\bin\mvn.cmd"
) else (
    set MVN=mvn
)

echo Using Maven: %MVN%

rem If mysql client exists, remind user how to create the DB
where mysql >nul 2>&1
if %ERRORLEVEL%==0 (
    echo.
    echo MySQL client found on PATH.
    echo If you haven't created the database, run:
    echo mysql -u root -p ^< "%SCRIPT_DIR%database\schema.sql"
    echo.
) else (
    echo.
    echo MySQL client not found. Make sure the database 'banking_system' exists.
    echo You can run the SQL manually with a MySQL client.
    echo.
)

rem Run the application
%MVN% clean compile exec:java %*

endlocal
