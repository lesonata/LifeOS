@echo off
setlocal
cd /d "%~dp0"

where java >nul 2>nul
if errorlevel 1 (
    echo Java was not found. Install a JDK and add java to PATH.
    pause
    exit /b 1
)
where javac >nul 2>nul
if errorlevel 1 (
    echo javac was not found. Install a JDK and add javac to PATH.
    pause
    exit /b 1
)

set "DRIVER=lib\mysql-connector-java-8.0.11.jar"
if not exist "%DRIVER%" (
    echo MySQL JDBC driver is missing: %DRIVER%
    echo See README.md for setup instructions.
    pause
    exit /b 1
)
if not exist "db.properties" (
    echo db.properties is missing. Copy db.properties.example to db.properties and set your MySQL password.
    pause
    exit /b 1
)

if not exist out mkdir out
javac -encoding UTF-8 -cp "%DRIVER%" -sourcepath src -d out src\lifeos\App.java
if errorlevel 1 (
    echo Compilation failed.
    pause
    exit /b 1
)
java -cp "out;%DRIVER%" lifeos.App
if errorlevel 1 pause
