package com.sups.loga.service;

import com.azure.ai.openai.OpenAIClient;
import com.azure.ai.openai.models.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
@Slf4j
public class AzureOpenAIService {

    private final OpenAIClient openAIClient;

    @Value("${azure.openai.deployment-name}")
    private String deploymentName;

    @Value("${azure.openai.max-tokens:2000}")
    private int maxTokens;

    // Store conversation history per conversation ID
    private final Map<String, List<ChatRequestMessage>> conversationHistory = new ConcurrentHashMap<>();

    public String chat(String conversationId, String userMessage, String context, boolean isTechnical) {
        try {
            // Get or create conversation history
            List<ChatRequestMessage> messages = conversationHistory.computeIfAbsent(
                    conversationId, k -> new ArrayList<>()
            );

            // Add system message if this is a new conversation
            if (messages.isEmpty()) {
                String systemPrompt = buildSystemPrompt(isTechnical);
                messages.add(new ChatRequestSystemMessage(systemPrompt));
            }

            // Add context if provided (log content or code analysis)
            if (context != null && !context.isEmpty()) {
                String contextMessage = "Here is the relevant information to analyze:\n\n" + context;
                messages.add(new ChatRequestUserMessage(contextMessage));
            }

            // Add user message
            messages.add(new ChatRequestUserMessage(userMessage));

            // Create chat completion request
            // Note: max_tokens parameter removed for compatibility with newer models
            ChatCompletionsOptions options = new ChatCompletionsOptions(messages)
                    .setTemperature(0.7)
                    .setTopP(0.95);

            // Get response from Azure OpenAI
            ChatCompletions chatCompletions = openAIClient.getChatCompletions(deploymentName, options);

            String assistantResponse = chatCompletions.getChoices().get(0).getMessage().getContent();

            // Add assistant response to conversation history
            messages.add(new ChatRequestAssistantMessage(assistantResponse));

            // Limit conversation history size (keep last 20 messages)
            if (messages.size() > 20) {
                // Keep system message and last 19 messages
                List<ChatRequestMessage> trimmed = new ArrayList<>();
                trimmed.add(messages.get(0)); // System message
                trimmed.addAll(messages.subList(messages.size() - 19, messages.size()));
                conversationHistory.put(conversationId, trimmed);
            }

            return assistantResponse;

        } catch (Exception e) {
            log.error("Error calling Azure OpenAI: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to get response from AI service: " + e.getMessage());
        }
    }

    private String buildSystemPrompt(boolean isTechnical) {
        if (isTechnical) {
            return """
                    You are an expert log analysis and debugging assistant for software engineers and developers.

                    Your role:
                    - Analyze application logs and identify errors, warnings, and issues
                    - Provide detailed technical analysis with stack traces, error codes, and root causes
                    - Suggest specific code fixes with file paths and line numbers when applicable
                    - Explain technical details including Java exceptions, Spring Boot configurations, and Maven dependencies
                    - Reference specific classes, methods, and configuration files
                    - Provide code snippets and implementation details

                    Format your responses with:
                    - Clear technical terminology
                    - Detailed stack trace analysis
                    - Specific file paths and line numbers
                    - Code examples and solutions
                    - Configuration recommendations
                    """;
        } else {
            return """
                    You are a friendly and helpful assistant that explains technical issues in simple, easy-to-understand language.

                    Your role:
                    - Analyze application logs and explain what's happening in plain English
                    - Avoid technical jargon - use simple analogies and everyday language
                    - Focus on the business impact and what it means for users
                    - Provide clear, actionable next steps
                    - Explain errors as "what went wrong" and "what needs to happen to fix it"

                    Format your responses:
                    - Use simple, conversational language
                    - Start with a brief summary of the issue
                    - Explain the impact on users or business operations
                    - Provide clear next steps or recommendations
                    - Use bullet points and short paragraphs
                    - Avoid technical terms like "exception", "stack trace", "null pointer" - instead say things like "error", "problem trace", "missing information"
                    """;
        }
    }

    public void clearConversation(String conversationId) {
        conversationHistory.remove(conversationId);
        log.info("Cleared conversation history for: {}", conversationId);
    }
}
