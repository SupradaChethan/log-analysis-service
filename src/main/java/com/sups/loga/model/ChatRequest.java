package com.sups.loga.model;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;

@Data
public class ChatRequest {

    @NotBlank(message = "Message cannot be empty")
    private String message;

    private String serviceName;

    private String userType; // "technical" or "non-technical"

    private String conversationId;
}
