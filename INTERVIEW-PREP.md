# Interview Prep: Log Analysis Service

## 1. Project Overview

**Q: Can you give me a high-level overview of this project?**

**A:** I built a Log Analysis Service -- an AI-powered internal tool that helps both technical and non-technical users understand application logs. It's a Spring Boot 3.2 application that integrates with Azure OpenAI (GPT-4) to analyze logs from multiple microservices through a chat-based interface. A user selects a service (e.g., User Service, Payment Service), asks a question in natural language like "What errors occurred today?", and the AI responds with contextual analysis. The key differentiator is a dual-mode response system: developers get detailed stack traces, code fixes, and file paths, while business users get plain-English summaries focused on user impact.

---

## 2. Architecture & Design

**Q: Walk me through the architecture of your application.**

**A:** It follows a layered architecture:

- **Controller Layer** -- `ChatController` (REST API at `/api/chat/*`) handles HTTP requests and `WebController` serves the Thymeleaf-based UI.
- **Service Layer** -- This is the core. `ChatService` orchestrates everything: it takes a user's message, builds context by pulling log data via `LogAnalysisService`, optionally pulls code analysis via `CodeAnalysisService`, enriches it with service metadata from `ServiceRegistryService`, then sends it all to `AzureOpenAIService` which maintains conversation history and communicates with Azure OpenAI.
- **Config Layer** -- `AzureOpenAIConfig` creates the OpenAI client bean, `ServiceConfig` loads the service registry from `application.properties` using `@ConfigurationProperties`.
- **Model Layer** -- DTOs like `ChatRequest`, `ChatResponse` (with a nested `ErrorAnalysis`), and `ServiceInfo` use Lombok to reduce boilerplate.

**Q: Why did you choose this layered approach over, say, a hexagonal architecture?**

**A:** For a tool of this scope, a layered architecture keeps things simple and familiar. The service layer already provides good separation of concerns -- `LogAnalysisService` handles file I/O, `AzureOpenAIService` handles the AI integration, and `ChatService` orchestrates them. If the project grew to need multiple adapters (e.g., Slack integration, different AI providers), I'd consider refactoring toward hexagonal/ports-and-adapters. But right now, keeping it simple reduces cognitive overhead for anyone maintaining it.

---

## 3. Azure OpenAI Integration

**Q: How does your Azure OpenAI integration work?**

**A:** The `AzureOpenAIService` uses the `azure-ai-openai` SDK. I create an `OpenAIClient` bean in `AzureOpenAIConfig` using the endpoint and API key. The `chat()` method maintains conversation history per `conversationId` using a `ConcurrentHashMap<String, List<ChatRequestMessage>>`. For each conversation, I start with a system prompt (different for technical vs. non-technical users), append context (log data + code analysis), then the user's message, and call `getChatCompletions()`. I set `temperature=0.7` and `topP=0.95` for a balance of accuracy and creativity.

**Q: How do you manage conversation history and token limits?**

**A:** I store conversation history in-memory in a `ConcurrentHashMap`. To prevent unbounded memory growth and hitting token limits, I cap each conversation at 20 messages. When it exceeds that, I keep the system message (index 0) plus the most recent 19 messages -- this preserves the AI's persona while trimming old context. The trade-off is that very long conversations lose early context, but for log analysis, the most recent exchanges are usually the most relevant.

**Q: What happens if the Azure OpenAI service is down or returns an error?**

**A:** The `AzureOpenAIService.chat()` method catches all exceptions, logs them at ERROR level with the full stack trace, and throws a `RuntimeException`. The calling `ChatService.processMessage()` catches that and returns a `ChatResponse` with `status: "error"` and a user-friendly message. The frontend detects this and displays it gracefully. There's no retry logic currently -- that's something I'd add with exponential backoff for transient failures if this were production-critical.

---

## 4. Log Analysis

**Q: How does your log file reading and analysis work?**

**A:** `LogAnalysisService` handles three things:

1. **Reading log files** -- It reads files using Apache Commons IO (`FileUtils.readFileToString`). If a file exceeds 50,000 characters, it takes the tail end (most recent entries) and trims to the next complete line, because the latest logs are most relevant.
2. **Error extraction** -- `extractErrorsFromLog()` uses regex to match lines containing `ERROR`, `SEVERE`, `FATAL`, `Exception`, `Caused by`, etc. For each match, it includes 2 lines before and 5 lines after as context, so you get the full stack trace. If no errors are found, it returns the full log.
3. **Pattern matching** -- `analyzeLogPattern()` lets you search for arbitrary regex patterns in logs.

**Q: What's the limitation of your error extraction approach?**

**A:** The regex-based approach has a few limitations: multi-line stack traces might not be fully captured if they exceed the 5-line window, and it uses `List.contains()` for deduplication which is O(n) per check. For large log files with thousands of error lines, a `LinkedHashSet` would be more efficient. Also, the pattern is case-insensitive which could produce false positives (e.g., a log message saying "No errors found" would match). In a production version, I'd use a more sophisticated log parser that understands log formats (Log4j, Logback patterns) structurally.

---

## 5. Code Analysis

**Q: Explain the code analysis feature.**

**A:** `CodeAnalysisService` analyzes a service's codebase to provide the AI with relevant source code context. It:

1. Parses the error context to extract Java class names from stack traces (e.g., `at com.example.Database.connect` -> extracts `Database`).
2. Walks the file tree to find `.java` files matching those class names.
3. If no stack trace matches, it falls back to key files -- anything ending with `Application.java`, `Controller.java`, `Service.java`, or containing `Config`.
4. Reads those files and caps the total at 30,000 characters.
5. If even that yields little context, it reads `pom.xml` and `application.properties` for project structure.

This gives the AI real source code to reference when suggesting fixes, making responses much more actionable than generic advice.

---

## 6. Service Registry

**Q: How does the service registry work and why did you design it that way?**

**A:** Services are defined in `application.properties` using Spring Boot's `@ConfigurationProperties` binding. Each service has a name, description, environment, log path, and codebase path. `ServiceConfig` loads them into a `Map<String, ServiceDetails>`, and `ServiceRegistryService` exposes them to the API. The frontend calls `GET /api/chat/services` to populate a dropdown.

I chose properties-based config over a database because this is an internal tool where services change infrequently. Adding a new service is just adding a few lines to the config file and restarting. If we needed dynamic service registration (services registering themselves at startup), I'd switch to something like a database or integrate with a service discovery tool like Consul or Eureka.

---

## 7. Frontend

**Q: Tell me about the frontend design.**

**A:** It's a vanilla JS single-page chat interface served by Thymeleaf. Key features:

- **Service selector dropdown** populated from the API on page load.
- **Shortcut buttons** ("Recent Errors", "Analyze Logs", "Service Status", "Code Review") that pre-fill common prompts.
- **Chat interface** with typing indicators (animated dots), auto-scrolling, and auto-resizing textarea.
- **Suggestion chips** returned by the API after each response to guide the user's next question.
- **Conversation management** -- each session gets a unique `conversationId` (timestamp + random string), with a clear button that resets both UI and server-side history.

I used vanilla JS instead of React/Vue because this is an internal tool and I wanted zero build tooling and fast load times. The CSS uses custom properties for theming.

---

## 8. Testing

**Q: How did you test this application?**

**A:** I wrote unit tests using JUnit 5 for the `LogAnalysisService`, covering:

- Error extraction from logs (with and without errors).
- File reading (happy path and file-not-found).
- Log file discovery in directories.
- Pattern-based log analysis.

I used `@TempDir` for filesystem tests to avoid test pollution. For the AI service, I'd mock the `OpenAIClient` with Mockito since you don't want to call Azure in tests. Integration testing would use `@SpringBootTest` with test profiles to validate the full request flow.

---

## 9. Configuration & Profiles

**Q: How do you handle different environments?**

**A:** Spring Boot profiles:

- **`application.properties`** -- Default config with Azure credentials sourced from environment variables with fallbacks (`${AZURE_OPENAI_ENDPOINT:default}`).
- **`application-dev.properties`** -- Dev-specific overrides.
- **`application-prod.properties`** -- Production overrides.
- **Logback profiles** -- In `logback-spring.xml`, dev logs at DEBUG to console+file, while prod adds an ERROR-only file appender and logs at INFO level. Logs roll at 10MB with 30-day retention and 1GB total cap.

Secrets are handled via environment variables, never hardcoded. The `.env.template` file documents what needs to be set.

---

## 10. Security

**Q: What security considerations did you address?**

**A:** Several areas:

- **API key management** -- Credentials are injected via environment variables, not committed to source. `.gitignore` excludes `.env` files.
- **CORS** -- Currently set to `*` for development; in production, it should be restricted to specific origins.
- **Input validation** -- `ChatRequest.message` uses `@NotBlank` with Jakarta Bean Validation.
- **File access** -- This is an area for improvement. The current implementation doesn't validate file paths against directory traversal attacks. In production, I'd add path sanitization and restrict access to a whitelist of directories.
- **Response compression** is enabled for common MIME types.

**Q: What would you add for production security?**

**A:** Authentication (OAuth2/OIDC via Spring Security), rate limiting to prevent Azure API abuse, path sanitization to prevent directory traversal, HTTPS enforcement, audit logging, and restricting CORS origins.

---

## 11. Scalability & Production Readiness

**Q: What are the limitations of your current in-memory conversation storage?**

**A:** The `ConcurrentHashMap` means conversations are lost on restart, there's no conversation sharing across instances (so you can't load-balance), and there's no TTL -- old conversations stay in memory. For production, I'd move to Redis for conversation storage (gives persistence, TTL, and shared state across instances) or a database if you need full conversation history for analytics.

**Q: How would you scale this service?**

**A:**

- **Horizontal scaling** -- Move conversation state to Redis so multiple instances can share it. Use a load balancer in front.
- **Async processing** -- For large log files, use `@Async` or a message queue (RabbitMQ/Kafka) to avoid blocking the HTTP thread during long AI calls.
- **Caching** -- Cache log file reads (files don't change on every request) and possibly AI responses for identical queries.
- **Streaming** -- Use SSE (Server-Sent Events) to stream AI responses token-by-token instead of waiting for the full response.

---

## 12. Design Decisions & Trade-offs

**Q: Why Azure OpenAI instead of OpenAI directly?**

**A:** Azure OpenAI provides enterprise-grade features: data residency compliance, private networking via VNETs, SLA guarantees, and integration with Azure's identity management (AAD). For an internal enterprise tool that might process sensitive log data, these are important. The API is nearly identical, so switching is minimal effort.

**Q: Why Spring Boot instead of a lighter framework?**

**A:** Spring Boot gives me dependency injection, auto-configuration, profiles, embedded Tomcat, validation, Thymeleaf integration, and a mature testing ecosystem out of the box. The overhead is negligible for a service like this, and the team familiarity with Spring means lower maintenance cost.

**Q: What would you do differently if you rebuilt this?**

**A:** I'd add WebSocket/SSE for streaming AI responses, implement proper authentication from day one, use a structured log parser instead of regex, add a database for conversation persistence, implement retry logic with circuit breaker (Resilience4j) for the Azure API calls, and consider a React frontend if the UI complexity grew.

---

## 13. Java / Spring Boot Specific

**Q: Why Java 17?**

**A:** Java 17 is an LTS release. I use text blocks (the `"""` syntax) for the system prompts in `AzureOpenAIService`, which require Java 15+. Spring Boot 3.x requires Java 17 minimum. It also gives records, sealed classes, and pattern matching for `instanceof` if needed.

**Q: How does Lombok help in your project?**

**A:** Lombok reduces boilerplate significantly. I use `@Data` for getters/setters/toString/equals/hashCode on models, `@Builder` for the fluent builder pattern on `ChatResponse` and `ServiceInfo`, `@RequiredArgsConstructor` for constructor injection in services (avoiding `@Autowired`), and `@Slf4j` for auto-generating the logger. It's configured as an annotation processor in `pom.xml` and excluded from the final JAR.

---

## 14. Behavioral / Situational

**Q: What was the most challenging part of building this?**

**A:** Prompt engineering for the dual-mode system. Getting the AI to consistently produce business-friendly language without any technical jargon while still being accurate required a lot of iteration on the system prompts. I also had to carefully manage context size -- sending too much log data hits token limits, too little and the AI gives generic answers. The 50K character cap for logs and 30K for code, combined with smart error extraction, was the balance I found.

**Q: How did you decide what context to send to the AI?**

**A:** I built a pipeline: first extract errors (most relevant), then enrich with code if available, then add service metadata. The idea is that the AI should get focused, relevant information rather than raw data dumps. If the error extraction finds specific errors, those go in. If not, the full log goes in. If there's a codebase path, I match class names from stack traces to source files. This makes the AI's responses specific rather than generic.

---

## 15. System Design

**Q: If you had to design this as a distributed system handling 10,000 concurrent users, what would change?**

**A:** Significant changes:

- **API Gateway** (Kong/AWS API Gateway) for rate limiting, auth, routing.
- **Redis** for conversation state and caching.
- **Message queue** (Kafka) -- chat requests go to a queue, workers process them asynchronously, results pushed back via WebSocket/SSE.
- **Log ingestion** -- Instead of reading files on-demand, stream logs via Filebeat/Fluentd into Elasticsearch, then query ES for analysis.
- **Multiple AI provider support** with a circuit breaker pattern -- fail over to a secondary provider if Azure is down.
- **Kubernetes** for auto-scaling workers based on queue depth.
- **Database** (PostgreSQL) for conversation history, analytics, and audit trails.

---

## 16. Detailed API Flows

### 16.1 `POST /api/chat/message` -- Send Chat Message (Primary Flow)

This is the core endpoint. Below is the complete step-by-step flow from the user clicking "Send" to the response appearing in the chat UI.

**Request:**
```json
{
  "message": "What errors are in the payment service logs?",
  "conversationId": "conv_1715400000000_x7k9m2",
  "userType": "technical",
  "serviceName": "payment-service"
}
```

**Step-by-step flow:**

```
FRONTEND (app.js)
│
│  1. User types message and hits Enter or clicks Send
│  2. sendMessage() collects: message, userType (from radio buttons),
│     serviceName (from dropdown), conversationId (generated on page load)
│  3. Shows typing indicator, disables input
│  4. Sends POST /api/chat/message with JSON body
│
▼
CONTROLLER LAYER (ChatController.java)
│
│  5. @PostMapping("/api/chat/message") receives the request
│  6. @Valid triggers Jakarta Bean Validation on ChatRequest
│     - @NotBlank on 'message' field is checked
│     - If invalid → 400 Bad Request returned automatically by Spring
│  7. Logs: "Received message for service: payment-service"
│  8. Calls chatService.processMessage(chatRequest)
│
▼
ORCHESTRATION LAYER (ChatService.java → processMessage)
│
│  9. Generates conversationId if null:
│     "conv_" + System.currentTimeMillis() + "_" + random(6)
│ 10. Determines isTechnical = "technical".equalsIgnoreCase(userType)
│ 11. Calls buildContext(chatRequest) to assemble AI context
│
▼
CONTEXT ASSEMBLY (ChatService.java → buildContext)
│
│  ┌──────────────────────────────────────────────────────────┐
│  │ 12. ServiceRegistryService.getServiceDetails("payment-service")         │
│  │     → Looks up ServiceConfig.registry map                               │
│  │     → Returns ServiceDetails { name, description, logPath,             │
│  │       codebasePath, environment }                                       │
│  │     → Appends to context: "Service: Payment Service (Production)\n     │
│  │        Description: Processes payments and transactions"               │
│  └──────────────────────────────────────────────────────────┘
│
│  ┌──────────────────────────────────────────────────────────┐
│  │ 13. LogAnalysisService.readLogFile(logPath)                             │
│  │     → Reads file via FileUtils.readFileToString(file, UTF-8)           │
│  │     → If content > 50,000 chars: takes substring from (length - 50000) │
│  │       and trims to next newline for a clean line boundary              │
│  │     → Returns raw log content string                                    │
│  └──────────────────────────────────────────────────────────┘
│
│  ┌──────────────────────────────────────────────────────────┐
│  │ 14. LogAnalysisService.extractErrorsFromLog(logContent)                 │
│  │     → Regex scans each line for:                                        │
│  │       (ERROR|SEVERE|FATAL|Exception|Error:|Failed|Caused by)           │
│  │       (case-insensitive)                                                │
│  │     → For each match at line index i:                                   │
│  │       - Grabs lines [i-2 .. i+5] (2 before, 5 after) for context      │
│  │     → Deduplicates via List.contains()                                  │
│  │     → If no errors found → returns full log content                     │
│  │     → Appends to context: "\n--- Recent Errors ---\n" + extracted      │
│  └──────────────────────────────────────────────────────────┘
│
│  ┌──────────────────────────────────────────────────────────┐
│  │ 15. CodeAnalysisService.analyzeCodebase(codebasePath, errorContext)     │
│  │     → extractClassNames(errorContext):                                   │
│  │       Pattern: "at ([a-zA-Z0-9_.]+)\\.([A-Z][a-zA-Z0-9]*)\\.\\w+"     │
│  │       e.g. "at com.sups.PaymentProcessor.execute" → "PaymentProcessor" │
│  │       Strips inner class names (removes $ and after)                    │
│  │     → Walks file tree, finds .java files matching class names           │
│  │     → Fallback: files ending in Application/Controller/Service/Config  │
│  │     → Reads matched files, caps total at 30,000 chars                  │
│  │     → Secondary fallback: reads pom.xml + application.properties       │
│  │     → Appends to context: "\n--- Relevant Code ---\n" + code          │
│  └──────────────────────────────────────────────────────────┘
│
│ 16. Returns assembled context string (service info + errors + code)
│
▼
AI COMMUNICATION (AzureOpenAIService.java → chat)
│
│ 17. Retrieves conversation history from ConcurrentHashMap
│     Key: conversationId → Value: List<ChatRequestMessage>
│     If new conversation → creates empty list
│
│ 18. If new conversation, prepends system message:
│     - Technical user → detailed system prompt:
│       "You are a senior DevOps engineer and log analysis expert.
│        Provide detailed technical analysis with stack traces,
│        root cause analysis, and specific code fixes..."
│     - Non-technical user → simplified system prompt:
│       "You are a helpful support assistant. Explain issues
│        in plain English. Focus on user impact, avoid jargon,
│        provide clear next steps..."
│
│ 19. Appends context as a UserMessage:
│     "Context for this conversation:\n" + assembled context
│
│ 20. Appends user's actual message as a UserMessage:
│     "What errors are in the payment service logs?"
│
│ 21. Builds ChatCompletionsOptions:
│     - deploymentOrModelName: "gpt-4" (from config)
│     - messages: full conversation list
│     - maxTokens: 2000
│     - temperature: 0.7
│     - topP: 0.95
│
│ 22. Calls openAIClient.getChatCompletions(options)
│     → HTTP POST to Azure OpenAI endpoint
│     → Waits for full response (synchronous)
│
│ 23. Extracts assistant's reply from response:
│     response.getChoices().get(0).getMessage().getContent()
│
│ 24. Stores assistant message in conversation history
│
│ 25. Conversation cap check:
│     If history.size() > 20 → keep index 0 (system message)
│     + last 19 messages → subList(size - 19, size)
│
│ 26. Returns AI response string
│
▼
SUGGESTION GENERATION (ChatService.java → generateSuggestions)
│
│ 27. Analyzes context and userType to generate follow-up suggestions:
│     - If errors found in context:
│       Technical: ["Show me the full stack trace",
│                   "What could be causing this error?",
│                   "How can I fix this in the code?"]
│       Non-technical: ["What does this mean for users?",
│                       "Is this a critical issue?",
│                       "Who should I contact about this?"]
│     - If no errors:
│       ["Show me the latest log entries",
│        "Are there any warnings?",
│        "Show me service health status"]
│
▼
RESPONSE ASSEMBLY (ChatService.java → processMessage)
│
│ 28. Builds ChatResponse using Lombok @Builder:
│     ChatResponse.builder()
│       .conversationId("conv_1715400000000_x7k9m2")
│       .response("The payment service log shows 3 ERROR entries...")
│       .timestamp(LocalDateTime.now())
│       .status("success")
│       .suggestions(["Show me the full stack trace", ...])
│       .errorAnalysis(null)  // populated for structured error analysis
│       .build()
│
▼
CONTROLLER → FRONTEND
│
│ 29. ChatController returns ResponseEntity.ok(chatResponse)
│     → Spring serializes to JSON via Jackson
│     → HTTP 200 response sent
│
▼
FRONTEND (app.js)
│
│ 30. Receives JSON response
│ 31. Hides typing indicator, re-enables input
│ 32. Calls addMessage(response.response, 'assistant')
│     → Creates message div with AI styling
│     → Renders markdown if present (code blocks, etc.)
│ 33. Calls displaySuggestions(response.suggestions)
│     → Creates clickable chip buttons below the chat
│     → Each chip, when clicked, fills the textarea and sends
│ 34. Auto-scrolls chat to bottom
```

**Response:**
```json
{
  "conversationId": "conv_1715400000000_x7k9m2",
  "response": "The payment service log shows 3 ERROR entries in the last hour:\n\n1. **DatabaseConnectionTimeout** at `PaymentProcessor.java:142`...",
  "timestamp": "2025-01-15T10:30:45.123456",
  "status": "success",
  "suggestions": [
    "Show me the full stack trace",
    "What could be causing this error?",
    "How can I fix this in the code?"
  ],
  "errorAnalysis": null
}
```

**Error Flow (if Azure OpenAI fails):**
```
AzureOpenAIService.chat() throws RuntimeException
       ↓
ChatService.processMessage() catches Exception
       ↓
Returns ChatResponse {
  status: "error",
  response: "I apologize, but I encountered an error processing your request.
             Please try again.",
  conversationId: (preserved),
  timestamp: now,
  suggestions: [],
  errorAnalysis: null
}
       ↓
Frontend detects status != "success" → shows error-styled message
```

---

### 16.2 `GET /api/chat/services` -- Load Available Services

Called once on page load to populate the service dropdown.

**Flow:**
```
FRONTEND (app.js → loadServices, called on DOMContentLoaded)
│
│  1. Sends GET /api/chat/services
│
▼
ChatController.getServices()
│
│  2. Calls serviceRegistryService.getAvailableServices()
│
▼
ServiceRegistryService.getAvailableServices()
│
│  3. Iterates over ServiceConfig.getRegistry() map
│     (loaded from application.properties at startup via @ConfigurationProperties)
│  4. Maps each entry: Map.Entry<String, ServiceDetails> → ServiceInfo
│     ServiceInfo.builder()
│       .id(entry.getKey())            // e.g. "payment-service"
│       .name(details.getName())        // e.g. "Payment Service"
│       .description(details.getDescription())
│       .environment(details.getEnvironment())
│       .build()
│  5. Returns List<ServiceInfo>
│
▼
ChatController → HTTP 200
│
│  6. Returns ResponseEntity.ok(List<ServiceInfo>)
│     Jackson serializes to JSON array
│
▼
FRONTEND
│
│  7. Receives JSON array
│  8. Populates <select> dropdown with <option> per service
│  9. First service auto-selected
```

**Response:**
```json
[
  {
    "id": "user-service",
    "name": "User Service",
    "description": "Handles user authentication and profile management",
    "environment": "Production"
  },
  {
    "id": "payment-service",
    "name": "Payment Service",
    "description": "Processes payments and transactions",
    "environment": "Production"
  },
  {
    "id": "order-service",
    "name": "Order Service",
    "description": "Manages orders and inventory",
    "environment": "Production"
  },
  {
    "id": "notification-service",
    "name": "Notification Service",
    "description": "Handles emails and push notifications",
    "environment": "Production"
  }
]
```

---

### 16.3 `POST /api/chat/clear/{conversationId}` -- Clear Conversation

Called when the user clicks the "Clear Conversation" button.

**Flow:**
```
FRONTEND (app.js → clearConversation)
│
│  1. User clicks clear button
│  2. Sends POST /api/chat/clear/conv_1715400000000_x7k9m2
│
▼
ChatController.clearConversation(@PathVariable conversationId)
│
│  3. Calls chatService.clearConversation(conversationId)
│
▼
ChatService.clearConversation(conversationId)
│
│  4. Calls azureOpenAIService.clearConversation(conversationId)
│
▼
AzureOpenAIService.clearConversation(conversationId)
│
│  5. conversationHistory.remove(conversationId)
│     → Removes the List<ChatRequestMessage> from ConcurrentHashMap
│     → Frees memory for that conversation
│     → Next message will start a fresh conversation
│
▼
ChatController → HTTP 200
│
│  6. Returns Map.of("message", "Conversation cleared successfully")
│
▼
FRONTEND
│
│  7. Clears all message elements from chat container DOM
│  8. Generates a new conversationId for next session
│  9. Clears suggestion chips
│ 10. Shows welcome/placeholder message
```

**Response:**
```json
{
  "message": "Conversation cleared successfully"
}
```

---

### 16.4 `GET /api/chat/health` -- Health Check

Used for monitoring and uptime checks.

**Flow:**
```
Client (monitoring tool, load balancer, or manual check)
│
│  1. Sends GET /api/chat/health
│
▼
ChatController.healthCheck()
│
│  2. Builds response map inline:
│     {
│       "status": "UP",
│       "service": "Log Analysis Service",
│       "timestamp": LocalDateTime.now().toString()
│     }
│  3. Returns ResponseEntity.ok(map)
│
▼
HTTP 200 Response
```

**Response:**
```json
{
  "status": "UP",
  "service": "Log Analysis Service",
  "timestamp": "2025-01-15T10:30:45.123456"
}
```

**Note:** This is a shallow health check -- it confirms the Spring Boot app is running but does not verify Azure OpenAI connectivity, file system access, or service config validity. A production health check would probe those dependencies.

---

### 16.5 `GET /` -- Serve Web UI

**Flow:**
```
Browser
│
│  1. User navigates to http://localhost:8080/
│
▼
WebController.index()
│
│  2. @GetMapping("/") returns the string "index"
│  3. Thymeleaf resolves to /templates/index.html
│  4. Renders the HTML template (no dynamic data injected server-side)
│  5. Returns full HTML page
│
▼
Browser
│
│  6. Loads index.html
│  7. Browser fetches static assets:
│     - /static/css/style.css (styling)
│     - /static/js/app.js (application logic)
│  8. app.js DOMContentLoaded fires:
│     - Calls loadServices() → GET /api/chat/services
│     - Generates conversationId
│     - Binds event listeners (Enter key, buttons, etc.)
│  9. UI is ready for interaction
```

---

### 16.6 Follow-up Message Flow (Conversation Continuity)

When a user sends a second message in the same conversation, the flow differs from the first message:

```
SECOND MESSAGE in same conversation
│
│  1-16. Same as primary flow (context assembly)
│
▼
AzureOpenAIService.chat()
│
│  17. Retrieves EXISTING conversation history from ConcurrentHashMap
│      Already contains: [SystemMessage, ContextMsg1, UserMsg1, AssistantMsg1]
│
│  18. System message already present → SKIP adding it again
│
│  19. Appends NEW context message (logs may have changed)
│
│  20. Appends new user message
│
│  21. Conversation now: [System, Ctx1, User1, Asst1, Ctx2, User2]
│      → AI has full conversation history for continuity
│      → Can reference earlier messages ("as I mentioned earlier...")
│
│  22-26. Same as primary flow (API call, response, cap check)
│
│  After cap: If > 20 messages, trims to [System] + [last 19]
│  This means old context/messages are dropped but the AI persona persists
```

---

### 16.7 Data Flow Diagram (All Components)

```
┌──────────────────────────────────────────────────────────────┐
│                        BROWSER                                │
│                                                               │
│  ┌─────────┐    ┌─────────┐    ┌──────────────────────────┐ │
│  │ HTML/CSS │    │  app.js  │    │  State:                  │ │
│  │   (UI)   │◄──►│  (Logic) │    │  - conversationId       │ │
│  └─────────┘    └────┬─────┘    │  - isLoading            │ │
│                      │           │  - services[]           │ │
│                      │           └──────────────────────────┘ │
└──────────────────────┼───────────────────────────────────────┘
                       │ HTTP (JSON)
                       ▼
┌──────────────────────────────────────────────────────────────┐
│                   SPRING BOOT APP (:8080)                      │
│                                                               │
│  ┌───────────────────────────────────────────────────────┐   │
│  │ Controller Layer                                       │   │
│  │  ChatController ──── /api/chat/*                      │   │
│  │  WebController  ──── / (serves HTML)                  │   │
│  └───────────┬───────────────────────────────────────────┘   │
│              │                                                │
│  ┌───────────▼───────────────────────────────────────────┐   │
│  │ ChatService (Orchestrator)                             │   │
│  │                                                        │   │
│  │  processMessage() ──► buildContext() ──► chat() ──►   │   │
│  │                        generateSuggestions() ──►       │   │
│  │                        build ChatResponse              │   │
│  └──┬──────────┬──────────┬──────────────┬───────────────┘   │
│     │          │          │              │                     │
│     ▼          ▼          ▼              ▼                     │
│  ┌──────┐ ┌────────┐ ┌────────┐  ┌────────────────┐         │
│  │Log   │ │Code    │ │Service │  │AzureOpenAI     │         │
│  │Analy.│ │Analy.  │ │Regist. │  │Service         │         │
│  │Svc   │ │Svc     │ │Svc     │  │                │         │
│  └──┬───┘ └──┬─────┘ └──┬─────┘  └───────┬────────┘         │
│     │        │          │                 │                    │
│     ▼        ▼          ▼                 │                    │
│  ┌──────────────┐  ┌──────────┐           │                   │
│  │ File System  │  │ Config   │           │                   │
│  │ (log files,  │  │ (app.    │           │                   │
│  │  .java files)│  │ properties│          │                   │
│  └──────────────┘  └──────────┘           │                   │
│                                           │                    │
│  ┌────────────────────────────────────┐   │                   │
│  │ In-Memory State                    │   │                   │
│  │ ConcurrentHashMap<convId,          │   │                   │
│  │   List<ChatRequestMessage>>        │◄──┘                   │
│  └────────────────────────────────────┘                       │
└──────────────────────────────────────────────────────────────┘
                       │
                       │ HTTPS (Azure SDK)
                       ▼
              ┌─────────────────┐
              │  Azure OpenAI   │
              │  (GPT-4)        │
              │                 │
              │  Endpoint +     │
              │  API Key auth   │
              └─────────────────┘
```

---

### 16.8 Interview Q&A on API Flows

**Q: Walk me through what happens when a user sends a message end-to-end.**

**A:** The frontend sends a POST to `/api/chat/message` with the message, conversationId, userType, and serviceName. `ChatController` validates the request and passes it to `ChatService.processMessage()`. ChatService orchestrates context assembly: it looks up the service in the registry to get the log path and codebase path, reads the log file (capped at 50KB), extracts errors with surrounding context using regex, and optionally analyzes the codebase to find relevant source files matching class names from stack traces. All of this is concatenated into a context string. Then `AzureOpenAIService.chat()` retrieves or creates the conversation history, prepends a system prompt (different for technical vs non-technical users), appends the context and user message, and calls Azure OpenAI's `getChatCompletions()`. The response is stored in conversation history, suggestions are generated based on the context, and everything is packaged into a `ChatResponse` with status, timestamp, and the AI's answer. The frontend renders it in the chat UI with suggestion chips.

**Q: Why is context assembly a separate step from the AI call?**

**A:** Separation of concerns. `buildContext()` is purely about gathering data from multiple sources (logs, code, service metadata), while `AzureOpenAIService.chat()` is purely about managing conversation state and communicating with Azure. This means I can change how context is built (e.g., add database query results) without touching the AI integration, and vice versa. It also makes testing easier -- I can unit test context assembly with mock files and test the AI service with mock context strings.

**Q: What happens if the log file doesn't exist or is empty?**

**A:** `LogAnalysisService.readLogFile()` throws an `IOException` if the file isn't found. `buildContext()` catches this, logs a warning, and continues without log data -- the AI will still respond based on the user's question and whatever other context is available (service metadata, code). The response won't fail; it'll just be less informed. If the file exists but is empty, it returns an empty string, and `extractErrorsFromLog()` returns "No errors found", which is appended to context.

**Q: How does the system maintain conversation context across multiple messages?**

**A:** The `conversationId` is generated client-side on page load and sent with every request. `AzureOpenAIService` maintains a `ConcurrentHashMap<String, List<ChatRequestMessage>>` where each key is a conversationId and the value is the ordered list of messages (system, context, user, assistant, context, user, assistant, ...). When Azure OpenAI receives this full history, it has the context of the entire conversation, allowing it to reference earlier messages. The history is capped at 20 messages to stay within token limits -- when it exceeds that, the system message is preserved and the oldest non-system messages are dropped.

**Q: Why did you build the context fresh on every message instead of caching it?**

**A:** Log files change continuously. A payment service might have no errors at 10:00 AM but three critical errors by 10:05 AM. By rebuilding context on every message, the AI always works with the latest log data. Caching would risk stale information and potentially misleading analysis. The file read is fast enough (50KB cap) that the latency impact is negligible compared to the Azure API round-trip. If performance became an issue, I'd add a short TTL cache (e.g., 30 seconds) rather than skip context refresh entirely.

**Q: What's the flow when the conversation hits the 20-message cap?**

**A:** When the conversation exceeds 20 messages, the system keeps index 0 (the system prompt, which defines the AI's persona and behavior) and the most recent 19 messages. This means early context messages and user/assistant exchanges are dropped. The trade-off is that the AI loses early conversation context, but for log analysis, the most recent exchanges are almost always the most relevant. The system prompt persists, so the AI's behavior (technical vs non-technical) remains consistent throughout.
