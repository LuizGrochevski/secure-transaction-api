package com.grochevski.securetx.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;

public class TransferDtos {

    public record TransferRequest(
            @NotBlank(message = "é obrigatória") String toPixKey,
            @NotNull(message = "é obrigatório")
            @DecimalMin(value = "0.01", message = "deve ser maior que zero")
            @Digits(integer = 15, fraction = 2, message = "deve ter no máximo 2 casas decimais")
            BigDecimal amount
    ) {}

    public record TransferResponse(
            Long id,
            String status,
            String challengeId,
            BigDecimal amount
    ) {}

    public record ConfirmMfaRequest(
            @NotBlank(message = "é obrigatório") String challengeId,
            @NotBlank(message = "é obrigatório")
            @Pattern(regexp = "\\d{6}", message = "deve ter 6 dígitos") String code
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
