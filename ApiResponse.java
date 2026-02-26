package com.taamsha.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.OffsetDateTime;

/**
 * Standardised API response envelope.
 *
 * Every endpoint returns this shape so the React frontend
 * has one consistent contract to handle:
 *
 * Success:
 * {
 *   "success": true,
 *   "message": "Content fetched successfully",
 *   "data": { ... },
 *   "timestamp": "2025-01-01T10:00:00+05:30"
 * }
 *
 * Error (handled by GlobalExceptionHandler):
 * {
 *   "success": false,
 *   "message": "Content not found",
 *   "data": null,
 *   "timestamp": "..."
 * }
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean success,
        String message,
        T data,
        OffsetDateTime timestamp,
        PageMeta page   // non-null only for paginated responses
) {

    // ── Static factory: success with data ─────────────────────
    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(true, message, data, OffsetDateTime.now(), null);
    }

    // ── Static factory: success with data + pagination meta ───
    public static <T> ApiResponse<T> ok(String message, T data, PageMeta page) {
        return new ApiResponse<>(true, message, data, OffsetDateTime.now(), page);
    }

    // ── Static factory: success, no body (e.g. DELETE) ────────
    public static <T> ApiResponse<T> ok(String message) {
        return new ApiResponse<>(true, message, null, OffsetDateTime.now(), null);
    }

    // ── Static factory: error ─────────────────────────────────
    public static <T> ApiResponse<T> error(String message) {
        return new ApiResponse<>(false, message, null, OffsetDateTime.now(), null);
    }

    /**
     * Pagination metadata surfaced in the response envelope
     * so the frontend never has to inspect HTTP headers.
     */
    public record PageMeta(
            int currentPage,
            int pageSize,
            long totalElements,
            int totalPages,
            boolean hasNext,
            boolean hasPrevious
    ) {}
}
