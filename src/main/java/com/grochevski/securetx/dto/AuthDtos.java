package com.grochevski.securetx.dto;

import jakarta.validation.constraints.*;

public class AuthDtos {

    public record RegisterRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 12) String password
    ) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record TokenResponse(String accessToken, String refreshToken) {}

    public record MfaVerifyRequest(
            @NotBlank String challengeId,
            @NotBlank @Size(min = 6, max = 6) String code
    ) {}
}
