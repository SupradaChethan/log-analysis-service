# Azure OpenAI Setup Checklist

Use this checklist to ensure you have everything configured correctly.

## ☐ Step 1: Azure Account & Access

- [ ] Azure account created ([portal.azure.com](https://portal.azure.com))
- [ ] Applied for Azure OpenAI access ([aka.ms/oai/access](https://aka.ms/oai/access))
- [ ] Received approval email from Microsoft

## ☐ Step 2: Create Azure OpenAI Resource

- [ ] Created Azure OpenAI resource in Azure Portal
- [ ] Selected appropriate region (East US, West Europe, etc.)
- [ ] Named resource (example: `log-analysis-openai-2025`)
- [ ] Resource deployment completed successfully

## ☐ Step 3: Deploy Model

- [ ] Accessed Azure OpenAI Studio ([oai.azure.com](https://oai.azure.com))
- [ ] Created model deployment
- [ ] Selected model:
  - [ ] GPT-4 (recommended for production)
  - [ ] GPT-3.5-Turbo (faster/cheaper alternative)
- [ ] Named deployment (example: `gpt-4`)
- [ ] Set token rate limit (10K-30K TPM)
- [ ] Deployment status shows "Succeeded"

## ☐ Step 4: Collect Credentials

Go to Azure Portal → Your OpenAI Resource → "Keys and Endpoint"

Copy these three values:

```
Endpoint:        https://_________________.openai.azure.com/
API Key:         _________________________________________
Deployment Name: _________________________________________
```

**Security Note:** Never commit API keys to Git! They're already in `.gitignore`.

## ☐ Step 5: Configure Application

Choose ONE of these options:

### Option A: Environment Variables (Recommended)

#### macOS/Linux:
```bash
export AZURE_OPENAI_ENDPOINT="https://your-resource.openai.azure.com/"
export AZURE_OPENAI_API_KEY="your-key-here"
export AZURE_OPENAI_DEPLOYMENT_NAME="gpt-4"
```

Add to `~/.bashrc` or `~/.zshrc` for persistence.

#### Windows PowerShell:
```powershell
$env:AZURE_OPENAI_ENDPOINT="https://your-resource.openai.azure.com/"
$env:AZURE_OPENAI_API_KEY="your-key-here"
$env:AZURE_OPENAI_DEPLOYMENT_NAME="gpt-4"
```

For permanent setup, add to System Environment Variables.

- [ ] Environment variables set
- [ ] Verified with `echo $AZURE_OPENAI_ENDPOINT` (Unix) or `echo $env:AZURE_OPENAI_ENDPOINT` (Windows)

### Option B: Configuration File

Edit `src/main/resources/application.properties`:

```properties
azure.openai.endpoint=https://your-actual-endpoint.openai.azure.com/
azure.openai.api-key=your-actual-api-key-here
azure.openai.deployment-name=gpt-4
```

- [ ] Updated application.properties with real values
- [ ] Saved the file

## ☐ Step 6: Test Connection

Run the connection test script:

```bash
./test-azure-connection.sh
```

Expected output:
```
✓ AZURE_OPENAI_ENDPOINT: https://...
✓ AZURE_OPENAI_API_KEY: 1234567890... (hidden)
✓ AZURE_OPENAI_DEPLOYMENT_NAME: gpt-4
✓ Successfully connected to Azure OpenAI!
```

- [ ] Test script runs successfully
- [ ] Connection test passes

## ☐ Step 7: Run Application

Start the application:

```bash
./run.sh          # Unix/Mac
run.bat           # Windows
# or
mvn spring-boot:run
```

- [ ] Application starts without errors
- [ ] See "Started LogAnalysisServiceApplication" in console
- [ ] Can access http://localhost:8080

## ☐ Step 8: Verify Chatbot

1. Open browser: http://localhost:8080
2. Type: "Hello, can you help me analyze logs?"
3. Click Send

Expected:
- [ ] Chatbot responds with a friendly message
- [ ] No error messages in browser or console

## Troubleshooting

### Problem: "Invalid API key"
- ✓ Check API key has no extra spaces
- ✓ Verify you're using KEY 1 or KEY 2 from Azure Portal
- ✓ Regenerate key in Azure Portal if needed

### Problem: "Deployment not found"
- ✓ Deployment name matches exactly (case-sensitive)
- ✓ Deployment status is "Succeeded" in Azure OpenAI Studio
- ✓ Wait 2-3 minutes after creating deployment

### Problem: "Endpoint not found" or 404
- ✓ Endpoint URL has trailing slash: `https://....openai.azure.com/`
- ✓ Resource name is correct
- ✓ Using correct Azure region

### Problem: Application won't start
- ✓ Java 17+ installed: `java -version`
- ✓ Maven installed: `mvn -version`
- ✓ Port 8080 is available
- ✓ Check console logs for specific errors

## Quick Reference

### Where to Find Things in Azure Portal

1. **Endpoint & API Key:**
   - Azure Portal → Your OpenAI Resource → "Keys and Endpoint" (left sidebar)

2. **Deployment Name:**
   - Azure OpenAI Studio → "Deployments" → Your deployment name

3. **Model Version:**
   - Azure OpenAI Studio → "Deployments" → Select deployment → View details

4. **Usage & Quotas:**
   - Azure Portal → Your OpenAI Resource → "Quotas" (left sidebar)

5. **Costs:**
   - Azure Portal → Cost Management → Cost Analysis

### API Pricing (Approximate)

| Model | Input | Output |
|-------|--------|---------|
| GPT-4 | $30/1M tokens | $60/1M tokens |
| GPT-3.5-Turbo | $0.50/1M tokens | $1.50/1M tokens |

*Prices vary by region. Check Azure Pricing Calculator for exact costs.*

## Need Help?

- 📖 [Azure OpenAI Documentation](https://learn.microsoft.com/azure/ai-services/openai/)
- 💬 [Azure Support](https://azure.microsoft.com/support/)
- 📧 Contact your development team

---

**Once all checkboxes are complete, you're ready to use the Log Analysis Service!** ✅
