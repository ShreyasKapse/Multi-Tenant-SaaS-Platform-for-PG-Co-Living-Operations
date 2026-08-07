package com.pgmanagement.ai.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.pgmanagement.ai.client.GeminiClient;
import com.pgmanagement.ai.dto.ChatResponse;
import com.pgmanagement.entity.User;
import com.pgmanagement.exception.ResourceNotFoundException;
import com.pgmanagement.repository.UserRepository;

/**
 * Orchestrates the AI chat flow:
 *
 * <ol>
 * <li>Resolve the authenticated user (from the JWT / Spring Security).</li>
 * <li>Gather role-aware application context from the database.</li>
 * <li>Build a prompt that forces Gemini to answer only from that context.</li>
 * <li>Call Gemini and return the reply.</li>
 * </ol>
 *
 * <p>
 * This keeps the {@link GeminiClient} purely about HTTP, the
 * {@link ContextDataService} purely about data, and the
 * {@link PromptBuilder} purely about prompt assembly — single responsibility
 * and easy to unit test.
 */
@Service
@Transactional
public class AIServiceImpl implements AIService {

    private static final Logger log = LoggerFactory.getLogger(AIServiceImpl.class);

    private final UserRepository userRepository;
    private final ContextDataService contextDataService;
    private final PromptBuilder promptBuilder;
    private final GeminiClient geminiClient;

    public AIServiceImpl(UserRepository userRepository,
            ContextDataService contextDataService,
            PromptBuilder promptBuilder,
            GeminiClient geminiClient) {
        this.userRepository = userRepository;
        this.contextDataService = contextDataService;
        this.promptBuilder = promptBuilder;
        this.geminiClient = geminiClient;
    }

    @Override
    public ChatResponse chat(String message, String userEmail) {

        // 1. Resolve the authenticated user from the JWT.
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        log.info("AI chat request from user '{}' (role {})", user.getEmail(), user.getRole());

        // 2. Gather role-aware context from the database.
        String context = contextDataService.buildContext(user);

        // 3. Build the prompt (system + app data + user question).
        String prompt = promptBuilder.build(user, context, message);

        // 4. Ask Gemini (only the real data is given to it — no guessing).
        String reply = geminiClient.generateContent(prompt);

        log.debug("AI chat reply generated for user '{}'", user.getEmail());

        return new ChatResponse(reply);
    }
}
