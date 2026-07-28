# Quick Start Guide

Get started with Log Analysis Service in 5 minutes!

## Step 1: Prerequisites

Ensure you have:
- ✅ Java 17 or higher installed
- ✅ Maven 3.6+ installed
- ✅ Azure OpenAI account and credentials

## Step 2: Configure Azure OpenAI

### Option A: Using Environment Variables (Recommended)

**macOS/Linux:**
```bash
export AZURE_OPENAI_ENDPOINT="https://your-resource.openai.azure.com/"
export AZURE_OPENAI_API_KEY="your-api-key"
export AZURE_OPENAI_DEPLOYMENT_NAME="gpt-4"
```

**Windows (Command Prompt):**
```cmd
set AZURE_OPENAI_ENDPOINT=https://your-resource.openai.azure.com/
set AZURE_OPENAI_API_KEY=your-api-key
set AZURE_OPENAI_DEPLOYMENT_NAME=gpt-4
```

**Windows (PowerShell):**
```powershell
$env:AZURE_OPENAI_ENDPOINT="https://your-resource.openai.azure.com/"
$env:AZURE_OPENAI_API_KEY="your-api-key"
$env:AZURE_OPENAI_DEPLOYMENT_NAME="gpt-4"
```

### Option B: Update Configuration File

Edit `src/main/resources/application.properties`:

```properties
azure.openai.endpoint=https://your-resource.openai.azure.com/
azure.openai.api-key=your-actual-api-key
azure.openai.deployment-name=gpt-4
```

## Step 3: Run the Application

### Using the Startup Script (Easiest)

**macOS/Linux:**
```bash
./run.sh
```

**Windows:**
```cmd
run.bat
```

### Using Maven Directly

```bash
mvn spring-boot:run
```

### Using Java JAR

```bash
mvn clean package
java -jar target/log-analysis-service-1.0.0.jar
```

## Step 4: Access the Application

Open your browser and go to:
```
http://localhost:8080
```

## Step 5: Start Analyzing Logs

### Example 1: Simple Question
1. Select your user type (Business User or Developer)
2. Type: "What errors should I look for in application logs?"
3. Click Send

### Example 2: Analyze a Log File
1. Enter log file path: `/var/log/application.log`
2. Type: "Analyze this log file for errors"
3. Click Send

### Example 3: Code Analysis
1. Enter log file path: `/var/log/app.log`
2. Enter codebase path: `/path/to/your/project`
3. Type: "What's causing this error and how can I fix it?"
4. Click Send

## Troubleshooting

### Build Errors

**Problem:** Maven build fails
```bash
# Clean and rebuild
mvn clean install -U
```

### Connection Errors

**Problem:** Can't connect to Azure OpenAI
- ✅ Check your endpoint URL format: `https://YOUR-RESOURCE.openai.azure.com/`
- ✅ Verify your API key is correct
- ✅ Ensure your deployment name matches your Azure deployment

**Problem:** Frontend can't connect to backend
- ✅ Ensure the application started successfully (check console logs)
- ✅ Verify you're accessing `http://localhost:8080` not `https://`
- ✅ Check if port 8080 is available (not used by another application)

### File Access Errors

**Problem:** "Log file not found"
- ✅ Use absolute paths, not relative paths
- ✅ Check file permissions
- ✅ Verify the path is correct

## What to Try Next

### For Business Users
- "Summarize the application status from the logs"
- "Are there any errors that affect users?"
- "When did the last error occur?"
- "What issues should the team know about?"

### For Developers
- "Show me all exceptions in the last hour"
- "Analyze this NullPointerException"
- "What's the root cause of this error?"
- "How can I fix this in the code?"
- "Show me the full stack trace"

## Common Use Cases

### 1. Daily Health Check
```
Log path: /var/log/myapp/application.log
Question: "Give me a summary of application health for today"
```

### 2. Error Investigation
```
Log path: /var/log/myapp/application.log
Codebase: /home/projects/myapp
Question: "What's causing the database connection errors?"
```

### 3. Performance Issues
```
Log path: /var/log/myapp/application.log
Question: "Are there any performance warnings?"
```

### 4. Code Fix Assistance
```
Log path: /var/log/myapp/error.log
Codebase: /home/projects/myapp
Question: "Show me how to fix this error in the code"
```

## Production Deployment

For production use:

1. **Set profile to production:**
   ```bash
   java -jar target/log-analysis-service-1.0.0.jar --spring.profiles.active=prod
   ```

2. **Use environment variables for secrets** (never hardcode API keys)

3. **Configure CORS** in `application-prod.properties` for your domain

4. **Enable HTTPS** with proper SSL certificates

5. **Set up monitoring** and health checks

## Need Help?

- 📖 Read the full [README.md](README.md) for detailed documentation
- 🐛 Check application logs in the console or log files
- 💬 Contact your development team for support

---

**Enjoy using Log Analysis Service!** 🚀
