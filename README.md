# Log Analysis Service

An intelligent log analysis service powered by Azure OpenAI, designed to help both technical and non-technical users understand application logs, identify errors, and get actionable solutions.

## Features

- **AI-Powered Log Analysis**: Automatically analyze application logs and identify errors, warnings, and issues
- **Dual-Mode Responses**:
  - **Business User Mode**: Simple, jargon-free explanations for non-technical users
  - **Developer Mode**: Detailed technical analysis with stack traces and code solutions
- **Code Analysis**: Analyze Spring Boot codebases to identify root causes and suggest fixes
- **Interactive Chatbot**: User-friendly chat interface for natural language queries
- **Production-Ready**: Professional-grade UI suitable for internal employee use
- **Comprehensive Logging**: Built-in Logback configuration for robust application logging

## Technology Stack

- **Backend**: Java 17, Spring Boot 3.2.1, Maven
- **AI Integration**: Azure OpenAI (GPT-4)
- **Frontend**: HTML, CSS, JavaScript (Vanilla)
- **Template Engine**: Thymeleaf
- **Logging**: Logback
- **Package Structure**: com.sups.loga

## Prerequisites

- Java 17 or higher
- Maven 3.6+
- Azure OpenAI account with API credentials
- An Azure OpenAI deployment (e.g., GPT-4)

## Setup Instructions

### 1. Configure Azure OpenAI

You need to set up your Azure OpenAI credentials. You can do this in two ways:

**Option A: Environment Variables (Recommended for production)**

```bash
export AZURE_OPENAI_ENDPOINT=https://your-resource-name.openai.azure.com/
export AZURE_OPENAI_API_KEY=your-api-key-here
export AZURE_OPENAI_DEPLOYMENT_NAME=gpt-4
```

**Option B: Update application.properties**

Edit `src/main/resources/application.properties` and replace the placeholder values:

```properties
azure.openai.endpoint=https://your-resource-name.openai.azure.com/
azure.openai.api-key=your-api-key-here
azure.openai.deployment-name=gpt-4
```

### 2. Build the Application

```bash
mvn clean install
```

### 3. Run the Application

**Development Mode:**
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

**Production Mode:**
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=prod
```

**Or run the JAR directly:**
```bash
java -jar target/log-analysis-service-1.0.0.jar
```

### 4. Access the Application

Open your browser and navigate to:
```
http://localhost:8080
```

## Usage Guide

### For Business Users (Marketing, Operations, etc.)

1. Select **"Business User"** from the user type dropdown
2. Enter the path to your application log file (e.g., `/var/logs/app.log`)
3. Ask questions in plain English:
   - "What errors occurred today?"
   - "Is the application running normally?"
   - "What does this error mean for our users?"
4. Receive simple, easy-to-understand explanations

### For Developers

1. Select **"Developer"** from the user type dropdown
2. Provide:
   - Log file path
   - Codebase path (optional, for code analysis)
3. Ask technical questions:
   - "Show me the stack trace for this error"
   - "What's causing the NullPointerException?"
   - "How can I fix this in the code?"
4. Receive detailed technical analysis with code snippets and solutions

## API Endpoints

### Chat Message
```http
POST /api/chat/message
Content-Type: application/json

{
  "message": "What errors are in the log?",
  "conversationId": "conv_123",
  "userType": "technical",
  "logFilePath": "/path/to/app.log",
  "codebasePath": "/path/to/project"
}
```

### Clear Conversation
```http
POST /api/chat/clear/{conversationId}
```

### Find Log Files
```http
GET /api/chat/logs?directory=/path/to/logs
```

### Health Check
```http
GET /api/chat/health
```

## Project Structure

```
log-analysis-service/
├── src/
│   ├── main/
│   │   ├── java/com/sups/loga/
│   │   │   ├── config/              # Configuration classes
│   │   │   ├── controller/          # REST controllers
│   │   │   ├── model/               # DTOs and models
│   │   │   ├── service/             # Business logic
│   │   │   └── LogAnalysisServiceApplication.java
│   │   └── resources/
│   │       ├── static/
│   │       │   ├── css/             # Stylesheets
│   │       │   └── js/              # JavaScript
│   │       ├── templates/           # Thymeleaf templates
│   │       ├── application.properties
│   │       ├── application-dev.properties
│   │       ├── application-prod.properties
│   │       └── logback-spring.xml
│   └── test/                        # Test classes
├── pom.xml
└── README.md
```

## Configuration

### Application Properties

Key configuration options in `application.properties`:

- `server.port`: Application port (default: 8080)
- `azure.openai.*`: Azure OpenAI configuration
- `logging.*`: Logging configuration
- `spring.servlet.multipart.max-file-size`: Max file upload size

### Logback Configuration

The application uses Logback for logging with:
- **Console output**: All log levels
- **File output**: Rolling file appender (10MB files, 30-day retention)
- **Error file**: Separate file for ERROR level logs
- **Profile-specific**: Different configurations for dev and prod

## Security Considerations

For production deployment:

1. **Secure API Keys**: Never commit API keys to version control. Use environment variables or secure vaults.
2. **CORS Configuration**: Update `spring.web.cors.allowed-origins` in production properties to restrict origins.
3. **File Access**: Implement proper file path validation to prevent directory traversal attacks.
4. **Authentication**: Consider adding authentication/authorization for production use.
5. **HTTPS**: Use HTTPS in production environments.

## Troubleshooting

### Common Issues

**Issue**: "Failed to get response from AI service"
- **Solution**: Check your Azure OpenAI credentials and endpoint configuration

**Issue**: "Log file not found"
- **Solution**: Verify the log file path is correct and the application has read permissions

**Issue**: "Cannot read log file"
- **Solution**: Check file permissions and ensure the application user has read access

**Issue**: Frontend shows connection error
- **Solution**: Ensure the backend is running on the correct port (8080 by default)

## Future Enhancements

Potential features for future versions:
- File upload support for log files
- Real-time log streaming and analysis
- Integration with monitoring tools (Prometheus, Grafana)
- Multi-language support
- Export analysis reports to PDF
- User authentication and role-based access
- Database storage for conversation history
- Scheduled log analysis jobs

## Contributing

This is an internal tool. For feature requests or bug reports, please contact the development team.

## License

Internal use only - All rights reserved

## Support

For questions or support, please contact:
- Development Team: [your-email@company.com]
- Documentation: [Internal wiki link]

---

**Version**: 1.0.0
**Last Updated**: 2025
