package com.grochevski.securetx.dto;

import java.time.Instant;

/** Formato único de erro devolvido pela API. */
public record ApiError(int status, String message, Instant timestamp) {

    public static ApiError of(int status, String message) {
        return new ApiError(status, message, Instant.now());
    }
}
