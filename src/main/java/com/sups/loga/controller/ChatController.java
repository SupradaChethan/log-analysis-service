package com.sups.loga.controller;

import com.sups.loga.model.ChatRequest;
import com.sups.loga.model.ChatResponse;
import com.sups.loga.model.ServiceInfo;
import com.sups.loga.service.ChatService;
import com.sups.loga.service.ServiceRegistryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class ChatController {

    private final ChatService chatService;
    private final ServiceRegistryService serviceRegistryService;

    @PostMapping("/message")
    public ResponseEntity<ChatResponse> sendMessage(@Valid @RequestBody ChatRequest request) {
        log.info("Received chat message: {} (conversationId: {}, service: {})",
                request.getMessage(), request.getConversationId(), request.getServiceName());

        ChatResponse response = chatService.processMessage(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/clear/{conversationId}")
    public ResponseEntity<Map<String, String>> clearConversation(@PathVariable String conversationId) {
        log.info("Clearing conversation: {}", conversationId);
        chatService.clearConversation(conversationId);
        return ResponseEntity.ok(Map.of("message", "Conversation cleared successfully"));
    }

    @GetMapping("/services")
    public ResponseEntity<List<ServiceInfo>> getServices() {
        List<ServiceInfo> services = serviceRegistryService.getAvailableServices();
        return ResponseEntity.ok(services);
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "Log Analysis Service",
                "timestamp", java.time.LocalDateTime.now().toString()
        ));
    }
}
