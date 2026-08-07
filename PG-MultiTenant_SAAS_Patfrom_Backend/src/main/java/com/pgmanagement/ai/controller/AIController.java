package com.pgmanagement.ai.controller;

import java.security.Principal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.pgmanagement.ai.dto.ChatRequest;
import com.pgmanagement.ai.dto.ChatResponse;
import com.pgmanagement.ai.service.AIService;
import com.pgmanagement.dto.ApiResponse;

import jakarta.validation.Valid;

/**
 * REST controller exposing the AI chat assistant.
 *
 * <p>
 * The endpoint is protected by the application's global security config
 * (any authenticated user). The current user is resolved from
 * {@link Principal}, which Spring Security populates from the validated JWT —
 * no changes to the existing authentication flow are required.
 */
@RestController
@RequestMapping("/api/ai")
public class AIController {

    private static final Logger log = LoggerFactory.getLogger(AIController.class);

    private final AIService aiService;

    public AIController(AIService aiService) {
        this.aiService = aiService;
    }

    /**
     * POST /api/ai/chat
     *
     * <p>
     * Request body: {@code { "message": "When is my rent due?" }}
     * <p>
     * Response body: {@code { "reply": "Your rent is due on 5 August." }}
     */
    @PostMapping("/chat")
    public ResponseEntity<ApiResponse<ChatResponse>> chat(
            @Valid @RequestBody ChatRequest request,
            Principal principal) {

        String userEmail = principal.getName();
        log.debug("Received AI chat request from {}", userEmail);

        ChatResponse response = aiService.chat(request.message(), userEmail);

        return ResponseEntity.ok(new ApiResponse<>(true, "AI response generated", response));
    }
}
