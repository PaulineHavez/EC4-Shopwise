package com.shopwise.app.exception;

import java.time.LocalDateTime;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Single JSON format for every error returned by the API.
 *
 * {
 *   "timestamp": "2026-11-30T14:32:10",
 *   "status": 400,
 *   "error": "Bad Request",
 *   "message": "Validation failed",
 *   "path": "/api/commands",
 *   "fieldErrors": { "lines": "A sale must contain at least one line" }   // only for validation errors
 * }
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors
) {}
