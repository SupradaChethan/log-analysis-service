package com.sups.loga.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatResponse {

    private String conversationId;

    private String response;

    private LocalDateTime timestamp;

    private String status; // "success", "error", "partial"

    private List<String> suggestions;

    private ErrorAnalysis errorAnalysis;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ErrorAnalysis {
        private String errorType;
        private String severity;
        private String affectedComponent;
        private String rootCause;
        private List<String> recommendedActions;
        private String codeSnippet;
    }
}
