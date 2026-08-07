package com.pgmanagement.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for the AI chat assistant endpoint
 * ({@code POST /api/ai/chat}).
 *
 * @param message the user's question, e.g. "When is my rent due?"
 */
public record ChatRequest(
        @NotBlank(message = "Message must not be blank") @Size(max = 2000, message = "Message must be at most 2000 characters") String message) {
}
