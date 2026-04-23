package com.example.assessment.controller;

import com.example.assessment.service.CommentService.GuardrailException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

// Global exception handler — returns clean JSON error responses
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // Redis guardrail violations → 429
    @ExceptionHandler(GuardrailException.class)
    public ResponseEntity<Map<String, Object>> handleGuardrailException(GuardrailException ex) {
        log.warn("Guardrail rejected request: {}", ex.getMessage());
        return ResponseEntity.status(ex.getHttpStatus()).body(buildError(ex.getHttpStatus(), ex.getMessage()));
    }

    // Resource not found → 404
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, Object>> handleRuntimeException(RuntimeException ex) {
        log.error("Runtime exception: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(buildError(404, ex.getMessage()));
    }

    // Unexpected errors → 500
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGenericException(Exception ex) {
        log.error("Unexpected error: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(buildError(500, "Internal server error"));
    }

    // Builds error response with timestamp
    private Map<String, Object> buildError(int status, String message) {
        Map<String, Object> error = new LinkedHashMap<>();
        error.put("timestamp", LocalDateTime.now().toString());
        error.put("status", status);
        error.put("message", message);
        return error;
    }
}