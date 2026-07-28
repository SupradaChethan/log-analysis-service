#!/bin/bash

# Azure OpenAI Connection Test Script

echo "Testing Azure OpenAI Connection..."
echo ""

# Check if environment variables are set
if [ -z "$AZURE_OPENAI_ENDPOINT" ]; then
    echo "❌ AZURE_OPENAI_ENDPOINT is not set"
    MISSING=true
else
    echo "✓ AZURE_OPENAI_ENDPOINT: $AZURE_OPENAI_ENDPOINT"
fi

if [ -z "$AZURE_OPENAI_API_KEY" ]; then
    echo "❌ AZURE_OPENAI_API_KEY is not set"
    MISSING=true
else
    echo "✓ AZURE_OPENAI_API_KEY: ${AZURE_OPENAI_API_KEY:0:10}... (hidden)"
fi

if [ -z "$AZURE_OPENAI_DEPLOYMENT_NAME" ]; then
    echo "❌ AZURE_OPENAI_DEPLOYMENT_NAME is not set"
    MISSING=true
else
    echo "✓ AZURE_OPENAI_DEPLOYMENT_NAME: $AZURE_OPENAI_DEPLOYMENT_NAME"
fi

echo ""

if [ "$MISSING" = true ]; then
    echo "⚠️  Some environment variables are missing."
    echo "The application will try to use values from application.properties"
    echo ""
fi

# Test API connection using curl
if [ ! -z "$AZURE_OPENAI_ENDPOINT" ] && [ ! -z "$AZURE_OPENAI_API_KEY" ]; then
    echo "Testing API connection..."

    # Remove trailing slash if present
    ENDPOINT=${AZURE_OPENAI_ENDPOINT%/}

    # Test the API
    HTTP_CODE=$(curl -s -o /dev/null -w "%{http_code}" \
        "${ENDPOINT}/openai/deployments?api-version=2023-05-15" \
        -H "api-key: ${AZURE_OPENAI_API_KEY}")

    if [ "$HTTP_CODE" = "200" ]; then
        echo "✓ Successfully connected to Azure OpenAI!"
        echo ""
        echo "Your configuration is correct. You can now run the application."
    else
        echo "❌ Connection failed (HTTP $HTTP_CODE)"
        echo ""
        echo "Possible issues:"
        echo "1. Check your API key is correct"
        echo "2. Verify the endpoint URL format"
        echo "3. Ensure your Azure OpenAI resource is deployed"
        echo "4. Check if your IP is allowed (if restrictions are set)"
    fi
else
    echo "Skipping API test (environment variables not set)"
fi

echo ""
echo "Next steps:"
echo "1. Set environment variables (see QUICKSTART.md)"
echo "2. Or update src/main/resources/application.properties"
echo "3. Run: ./run.sh or mvn spring-boot:run"
