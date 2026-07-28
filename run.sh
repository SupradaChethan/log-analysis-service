#!/bin/bash

# Log Analysis Service Startup Script

echo "========================================="
echo "  Log Analysis Service"
echo "========================================="
echo ""

# Set Java 17 if installed via Homebrew
if [ -d "/opt/homebrew/opt/openjdk@17" ]; then
    export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
    export PATH="$JAVA_HOME/bin:$PATH"
fi

# Check if Java is installed
if ! command -v java &> /dev/null; then
    echo "ERROR: Java is not installed or not in PATH"
    echo "Please install Java 17 or higher"
    echo "Run: brew install openjdk@17"
    exit 1
fi

# Check Java version
JAVA_VERSION=$(java -version 2>&1 | awk -F '"' '/version/ {print $2}' | cut -d'.' -f1)
if [ "$JAVA_VERSION" -lt 17 ]; then
    echo "ERROR: Java 17 or higher is required"
    echo "Current version: $JAVA_VERSION"
    exit 1
fi

echo "Java version: OK"

# Check if Maven is installed
if ! command -v mvn &> /dev/null; then
    echo "ERROR: Maven is not installed or not in PATH"
    echo "Please install Maven 3.6 or higher"
    exit 1
fi

echo "Maven: OK"
echo ""

# Check for environment variables
if [ -z "$AZURE_OPENAI_ENDPOINT" ] || [ -z "$AZURE_OPENAI_API_KEY" ]; then
    echo "WARNING: Azure OpenAI credentials not found in environment variables"
    echo "Please set the following environment variables:"
    echo "  - AZURE_OPENAI_ENDPOINT"
    echo "  - AZURE_OPENAI_API_KEY"
    echo "  - AZURE_OPENAI_DEPLOYMENT_NAME"
    echo ""
    echo "Or update src/main/resources/application.properties with your credentials"
    echo ""
    read -p "Continue anyway? (y/n) " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
        exit 1
    fi
fi

# Determine profile
PROFILE=${1:-dev}
echo "Starting application in $PROFILE mode..."
echo ""

# Build and run
echo "Building application..."
mvn clean package -DskipTests

if [ $? -eq 0 ]; then
    echo ""
    echo "Build successful!"
    echo "Starting Log Analysis Service..."
    echo "Access the application at: http://localhost:8080"
    echo ""
    echo "Press Ctrl+C to stop the application"
    echo ""

    mvn spring-boot:run -Dspring-boot.run.profiles=$PROFILE
else
    echo ""
    echo "ERROR: Build failed"
    exit 1
fi
