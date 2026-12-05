package com.grochevski.securetx.dto;

import jakarta.validation.constraints.*;

public class AuthDtos {

    public record RegisterRequest(
            @NotBlank(message = "é obrigatório") @Email(message = "deve ser um e-mail válido") String email,
            @NotBlank(message = "é obrigatória")
            @Size(min = 12, max = 128, message = "deve ter entre 12 e 128 caracteres") String password
    ) {}

    public record LoginRequest(
            @NotBlank(message = "é obrigatório") @Email(message = "deve ser um e-mail válido") String email,
            @NotBlank(message = "é obrigatória") String password
    ) {}

    public record TokenResponse(String accessToken, String refreshToken) {}

    public record MfaVerifyRequest(
            @NotBlank String challengeId,
            @NotBlank @Size(min = 6, max = 6) String code
    ) {}
}
