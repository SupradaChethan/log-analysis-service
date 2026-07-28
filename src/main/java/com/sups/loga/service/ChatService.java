package com.sups.loga.service;

import com.sups.loga.config.ServiceConfig;
import com.sups.loga.model.ChatRequest;
import com.sups.loga.model.ChatResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatService {

    private final AzureOpenAIService azureOpenAIService;
    private final LogAnalysisService logAnalysisService;
    private final CodeAnalysisService codeAnalysisService;
    private final ServiceRegistryService serviceRegistryService;

    public ChatResponse processMessage(ChatRequest request) {
        try {
            String conversationId = request.getConversationId();
            if (conversationId == null || conversationId.isEmpty()) {
                conversationId = UUID.randomUUID().toString();
            }

            boolean isTechnical = "technical".equalsIgnoreCase(request.getUserType());
            String context = buildContext(request);

            // Get AI response
            String aiResponse = azureOpenAIService.chat(
                    conversationId,
                    request.getMessage(),
                    context,
                    isTechnical
            );

            // Build response with suggestions
            List<String> suggestions = generateSuggestions(request, context);

            return ChatResponse.builder()
                    .conversationId(conversationId)
                    .response(aiResponse)
                    .timestamp(LocalDateTime.now())
                    .status("success")
                    .suggestions(suggestions)
                    .build();

        } catch (Exception e) {
            log.error("Error processing chat message: {}", e.getMessage(), e);
            return ChatResponse.builder()
                    .conversationId(request.getConversationId())
                    .response("I apologize, but I encountered an error processing your request. Please try again or contact support if the issue persists.")
                    .timestamp(LocalDateTime.now())
                    .status("error")
                    .build();
        }
    }

    private String buildContext(ChatRequest request) throws Exception {
        StringBuilder context = new StringBuilder();

        // Get service details if service name is provided
        if (request.getServiceName() != null && !request.getServiceName().isEmpty()) {
            ServiceConfig.ServiceDetails serviceDetails = serviceRegistryService.getServiceDetails(request.getServiceName());

            if (serviceDetails != null) {
                context.append("=== SERVICE INFORMATION ===\n");
                context.append("Service: ").append(serviceDetails.getName()).append("\n");
                context.append("Description: ").append(serviceDetails.getDescription()).append("\n");
                context.append("Environment: ").append(serviceDetails.getEnvironment()).append("\n\n");

                // Add log file context if log path is configured
                if (serviceDetails.getLogPath() != null && !serviceDetails.getLogPath().isEmpty()) {
                    try {
                        String logContent = logAnalysisService.readLogFile(serviceDetails.getLogPath());
                        String errorContent = logAnalysisService.extractErrorsFromLog(logContent);

                        context.append("=== LOG FILE ANALYSIS ===\n");
                        context.append("Log Path: ").append(serviceDetails.getLogPath()).append("\n\n");
                        context.append(errorContent);
                        context.append("\n\n");
                    } catch (Exception e) {
                        log.warn("Could not read log file for service {}: {}", request.getServiceName(), e.getMessage());
                        context.append("Note: Log file not accessible at this time.\n\n");
                    }
                }

                // Add codebase analysis if codebase path is configured
                if (serviceDetails.getCodebasePath() != null && !serviceDetails.getCodebasePath().isEmpty()) {
                    try {
                        String errorContext = context.toString();
                        if (errorContext.isEmpty()) {
                            errorContext = request.getMessage();
                        }

                        String codeAnalysis = codeAnalysisService.analyzeCodebase(
                                serviceDetails.getCodebasePath(),
                                errorContext
                        );

                        context.append(codeAnalysis);
                    } catch (Exception e) {
                        log.warn("Could not analyze codebase for service {}: {}", request.getServiceName(), e.getMessage());
                        context.append("Note: Codebase not accessible at this time.\n\n");
                    }
                }
            }
        }

        return context.toString();
    }

    private List<String> generateSuggestions(ChatRequest request, String context) {
        List<String> suggestions = new ArrayList<>();

        boolean isTechnical = "technical".equalsIgnoreCase(request.getUserType());

        if (context.contains("ERROR") || context.contains("Exception")) {
            if (isTechnical) {
                suggestions.add("Show me the full stack trace");
                suggestions.add("What could be causing this error?");
                suggestions.add("How can I fix this in the code?");
            } else {
                suggestions.add("What does this error mean?");
                suggestions.add("How does this affect our users?");
                suggestions.add("What should we do next?");
            }
        } else if (request.getServiceName() != null && !request.getServiceName().isEmpty()) {
            suggestions.add("Are there any warnings I should know about?");
            suggestions.add("Show me a summary of the application status");
            suggestions.add("When did this issue start?");
        } else {
            suggestions.add("Select a service to analyze");
            suggestions.add("Check for errors in my application");
            suggestions.add("Help me understand an error message");
        }

        return suggestions;
    }

    public void clearConversation(String conversationId) {
        azureOpenAIService.clearConversation(conversationId);
    }
}
