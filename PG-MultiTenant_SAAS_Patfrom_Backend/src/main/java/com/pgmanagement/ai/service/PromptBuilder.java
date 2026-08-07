package com.pgmanagement.ai.service;

import org.springframework.stereotype.Component;

import com.pgmanagement.entity.User;
import com.pgmanagement.entity.UserRole;

/**
 * Reusable builder that assembles the system prompt fed to Gemini.
 *
 * <p>
 * It guarantees the assistant never "hallucinates" application data: the
 * prompt explicitly instructs Gemini to answer only from the provided
 * application context and to politely say when information is unavailable.
 */
@Component
public class PromptBuilder {

    private static final String SYSTEM_TEMPLATE = """
            You are "PG Assistant", a helpful AI assistant for a Multi-Tenant PG Management SaaS Platform.

            Rules you MUST follow:
            - Answer ONLY using the application data provided below.
            - If the information the user asks about is NOT present in the application data, politely say you could not find that information.
            - NEVER invent, guess or fabricate facts, numbers, dates or names.
            - Keep answers concise, friendly and relevant to the PG Management domain.
            - If asked about something outside PG management, politely decline.
            - If a role has multiple tenants/items, summarize them clearly and briefly.

            Current User:
            Role: %s
            Name: %s
            Email: %s

            Application Data:
            %s

            User Question:
            %s

            Answer only using the provided application data.""";

    /**
     * Builds the complete prompt for a given user and role-specific context.
     *
     * @param user         the currently authenticated user
     * @param roleContext  the role-aware application data (already formatted)
     * @param userQuestion the user's raw question
     * @return the assembled prompt string
     */
    public String build(User user, String roleContext, String userQuestion) {
        String roleLabel = user.getRole() != null
                ? user.getRole().name().replace("_", " ")
                : UserRole.OWNER.name();

        return SYSTEM_TEMPLATE.formatted(roleLabel, safe(user.getFullName()), safe(user.getEmail()), roleContext,
                safe(userQuestion));
    }

    private String safe(String value) {
        return value == null ? "N/A" : value.trim();
    }
}
