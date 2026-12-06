package com.resumeanalyzer.dto;

import java.time.Instant;
import java.util.List;

/**
 * Standardized structured error payload returned by REST APIs.
 */
public record ApiErrorResponse(
        int status,
        String error,
        String message,
        String path,
        Instant timestamp,
        List<String> details
) {
    public ApiErrorResponse(int status, String error, String message, String path) {
        this(status, error, message, path, Instant.now(), List.of());
    }
}

