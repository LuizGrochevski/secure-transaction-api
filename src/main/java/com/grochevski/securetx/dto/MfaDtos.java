package com.grochevski.securetx.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class MfaDtos {

    public record MfaSetupResponse(String secret, String otpauthUri) {}

    public record MfaEnableRequest(
            @NotBlank(message = "é obrigatório")
            @Pattern(regexp = "\\d{6}", message = "deve ter 6 dígitos") String code
    ) {}

    public record MfaStatusResponse(boolean mfaEnabled) {}
}
