package com.leaderboard.read.infrastructure.rest;

import com.leaderboard.common.dto.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.UUID;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalArgument(IllegalArgumentException ex) {
        String traceId = generateTraceId();
        log.warn("Bad request traceId={}: {}", traceId, ex.getMessage());

        return ResponseEntity.badRequest()
                .body(ApiResponse.error(400, ex.getMessage(),
                        new ApiResponse.ApiError("BAD_REQUEST", null, ex.getMessage()), traceId));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGenericException(Exception ex) {
        String traceId = generateTraceId();
        log.error("Unhandled exception traceId={}: {}", traceId, ex.getMessage(), ex);

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error(500, "Internal server error",
                        new ApiResponse.ApiError("INTERNAL_ERROR", null,
                                "An unexpected error occurred. traceId=" + traceId),
                        traceId));
    }

    private String generateTraceId() {
        String traceId = UUID.randomUUID().toString().substring(0, 8);
        MDC.put("traceId", traceId);
        return traceId;
    }
}