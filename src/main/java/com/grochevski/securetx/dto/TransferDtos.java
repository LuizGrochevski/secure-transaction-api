package com.grochevski.securetx.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;

public class TransferDtos {

    public record TransferRequest(
            @NotBlank String toPixKey,
            @NotNull @DecimalMin("0.01") BigDecimal amount
    ) {}

    public record TransferResponse(
            Long id,
            String status,
            String challengeId,
            BigDecimal amount
    ) {}

    public record ConfirmMfaRequest(
            @NotBlank String challengeId,
            @NotBlank @Size(min = 6, max = 6) String code
    ) {}

    /** Item do extrato: nunca expõe entidades nem dados da outra parte além da chave PIX. */
    public record TransferView(
            Long id,
            String direction,
            String counterpartPixKey,
            BigDecimal amount,
            String status,
            Instant createdAt
    ) {}
}
