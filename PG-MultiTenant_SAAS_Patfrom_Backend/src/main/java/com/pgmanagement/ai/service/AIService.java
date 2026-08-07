package com.pgmanagement.ai.service;

import com.pgmanagement.ai.dto.ChatResponse;

/**
 * Service contract for the AI chat assistant.
 */
public interface AIService {

    /**
     * Processes a user's message: resolves the authenticated user, gathers
     * role-aware application context, builds a prompt and calls Gemini.
     *
     * @param message   the user's question
     * @param userEmail the currently authenticated user's email
     * @return the assistant's reply
     */
    ChatResponse chat(String message, String userEmail);
}
