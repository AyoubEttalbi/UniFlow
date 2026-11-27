package com.uniflow.shared.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ApiError(
        String code,
        String message,
        List<FieldViolation> details,
        Instant timestamp
) {
    public ApiError {
        details = details == null ? List.of() : List.copyOf(details);
        timestamp = timestamp == null ? Instant.now() : timestamp;
    }

    public static ApiError of(String code, String message) {
        return new ApiError(code, message, List.of(), Instant.now());
    }

    public static ApiError of(String code, String message, Instant timestamp) {
        return new ApiError(code, message, List.of(), timestamp);
    }

    public static ApiError of(String code, String message, List<FieldViolation> details) {
        return new ApiError(code, message, details, Instant.now());
    }

    public static ApiError of(String code, String message, List<FieldViolation> details, Instant timestamp) {
        return new ApiError(code, message, details, timestamp);
    }
}
