package com.pgmanagement.ai.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.pgmanagement.dto.ApiResponse;

/**
 * Rest advice dedicated to AI-related exceptions.
 *
 * <p>
 * Translating the {@link AiException} into a stable, structured
 * {@link ApiResponse} keeps the client contract consistent with the rest of
 * the application while logging the underlying cause for operators.
 */
@RestControllerAdvice
public class AiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(AiExceptionHandler.class);

    @ExceptionHandler(AiException.class)
    public ResponseEntity<ApiResponse<Object>> handleAiException(AiException ex) {
        log.error("AI service error: {}", ex.getMessage(), ex);
        ApiResponse<Object> response = new ApiResponse<>(false, ex.getMessage(), null);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(response);
    }
}
