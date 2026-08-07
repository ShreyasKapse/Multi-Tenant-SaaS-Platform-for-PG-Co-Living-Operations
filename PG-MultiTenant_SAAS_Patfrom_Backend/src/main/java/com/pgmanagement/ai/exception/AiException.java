package com.pgmanagement.ai.exception;

/**
 * Domain exception thrown when an AI-related operation fails (e.g. the Gemini
 * API is unreachable, returns an empty response, or is misconfigured).
 *
 * <p>This is intentionally distinct from the generic {@link RuntimeException}
 * so the {@link AiExceptionHandler} can translate it into a clean, structured
 * HTTP response for the client.
 */
public class AiException extends RuntimeException {

    public AiException(String message) {
        super(message);
    }

    public AiException(String message, Throwable cause) {
        super(message, cause);
    }
}
