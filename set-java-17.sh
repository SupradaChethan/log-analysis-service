#!/bin/bash

# Quick script to set Java 17 in current terminal session

echo "Setting Java 17 as JAVA_HOME..."
export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
export PATH="$JAVA_HOME/bin:$PATH"

echo ""
echo "✅ Java 17 activated!"
echo ""
echo "Current Java version:"
java -version
echo ""
echo "JAVA_HOME is set to:"
echo "$JAVA_HOME"
echo ""
echo "To make this permanent for new terminals, the configuration is already in ~/.zshrc"
echo ""
