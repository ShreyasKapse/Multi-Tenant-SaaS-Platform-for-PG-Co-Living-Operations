package com.pgmanagement.ai.client;

import java.util.List;

/**
 * Internal DTO mapped from the Google Gemini REST API response body for the
 * {@code generateContent} endpoint.
 */
public record GeminiApiResponse(List<Candidate> candidates) {

    /** A single generated candidate. */
    public record Candidate(Content content) {
    }

    /** The generated content (we read the first candidate's first text part). */
    public record Content(List<Part> parts) {
    }

    /** A piece of generated text. */
    public record Part(String text) {
    }
}
