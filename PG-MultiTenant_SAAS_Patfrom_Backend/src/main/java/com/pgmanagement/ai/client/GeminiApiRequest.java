package com.pgmanagement.ai.client;

import java.util.List;

/**
 * Internal DTO mapped to the Google Gemini REST API request body for the
 * {@code generateContent} endpoint.
 *
 * <p>
 * Only the fields needed by this integration are modelled ({@code 1.0}
 * generationConfig is omitted — the API defaults are fine for a chat
 * assistant). The classes in this file have intentionally small, immutable
 * shapes so they are trivial to serialize with Jackson.
 */
public record GeminiApiRequest(
        List<Content> contents,
        GenerationConfig generationConfig) {

    /** A single conversational turn. */
    public record Content(List<Part> parts) {
    }

    /** A single piece of content (we always send exactly one text part). */
    public record Part(String text) {
    }

    /**
     * Optional generation parameters. Kept small and configurable at the call
     * site; could be expanded to expose temperature/topP later.
     */
    public record GenerationConfig(double temperature) {
    }
}
