package com.leaderboard.common.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

/**
 * Standardized API response wrapper for all endpoints.
 *
 * @param <T> the type of the response payload
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean success,
        int status,
        String message,
        T data,
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSZ", timezone = "UTC")
        Instant timestamp,
        List<ApiError> errors,
        String traceId
) {

    /**
     * Creates a success response with HTTP 200.
     */
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, 200, "OK", data, Instant.now(), null, null);
    }

    /**
     * Creates a success response with the given status code and message.
     */
    public static <T> ApiResponse<T> success(int status, String message, T data) {
        return new ApiResponse<>(true, status, message, data, Instant.now(), null, null);
    }

    /**
     * Creates an accepted (HTTP 202) response — used by the write service for async processing.
     */
    public static <T> ApiResponse<T> accepted(String message, T data) {
        return new ApiResponse<>(true, 202, message, data, Instant.now(), null, null);
    }

    /**
     * Creates an error response.
     */
    public static <T> ApiResponse<T> error(int status, String message, List<ApiError> errors, String traceId) {
        return new ApiResponse<>(false, status, message, null, Instant.now(), errors, traceId);
    }

    /**
     * Creates an error response from a single error.
     */
    public static <T> ApiResponse<T> error(int status, String message, ApiError error, String traceId) {
        return new ApiResponse<>(false, status, message, null, Instant.now(),
                error != null ? List.of(error) : null, traceId);
    }

    /**
     * A single error detail used in the ApiResponse.
     */
    public record ApiError(
            String code,
            String field,
            String message
    ) {}
}