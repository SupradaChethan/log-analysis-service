@echo off
REM Log Analysis Service Startup Script for Windows

echo =========================================
echo   Log Analysis Service
echo =========================================
echo.

REM Check if Java is installed
java -version >nul 2>&1
if errorlevel 1 (
    echo ERROR: Java is not installed or not in PATH
    echo Please install Java 17 or higher
    pause
    exit /b 1
)

echo Java: OK

REM Check if Maven is installed
mvn -version >nul 2>&1
if errorlevel 1 (
    echo ERROR: Maven is not installed or not in PATH
    echo Please install Maven 3.6 or higher
    pause
    exit /b 1
)

echo Maven: OK
echo.

REM Check for environment variables
if "%AZURE_OPENAI_ENDPOINT%"=="" (
    echo WARNING: Azure OpenAI credentials not found in environment variables
    echo Please set the following environment variables:
    echo   - AZURE_OPENAI_ENDPOINT
    echo   - AZURE_OPENAI_API_KEY
    echo   - AZURE_OPENAI_DEPLOYMENT_NAME
    echo.
    echo Or update src/main/resources/application.properties with your credentials
    echo.
    set /p CONTINUE="Continue anyway? (y/n): "
    if /i not "%CONTINUE%"=="y" exit /b 1
)

REM Determine profile
set PROFILE=%1
if "%PROFILE%"=="" set PROFILE=dev

echo Starting application in %PROFILE% mode...
echo.

REM Build and run
echo Building application...
call mvn clean package -DskipTests

if errorlevel 1 (
    echo.
    echo ERROR: Build failed
    pause
    exit /b 1
)

echo.
echo Build successful!
echo Starting Log Analysis Service...
echo Access the application at: http://localhost:8080
echo.
echo Press Ctrl+C to stop the application
echo.

call mvn spring-boot:run -Dspring-boot.run.profiles=%PROFILE%
