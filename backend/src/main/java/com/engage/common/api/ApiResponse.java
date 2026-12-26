package com.engage.common.api;

import java.time.Instant;
import java.util.List;

public record ApiResponse<T>(
        boolean success,
        String message,
        T data,
        List<FieldErrorDetail> errors,
        Instant timestamp
) {
    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(true, message, data, null, Instant.now());
    }

    public static <T> ApiResponse<T> fail(String message, List<FieldErrorDetail> errors) {
        return new ApiResponse<>(false, message, null, errors, Instant.now());
    }

    public record FieldErrorDetail(String field, String message) {
    }
}
