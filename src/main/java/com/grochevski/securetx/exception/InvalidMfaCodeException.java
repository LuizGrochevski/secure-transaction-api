package com.grochevski.securetx.exception;

/**
 * Código TOTP incorreto (HTTP 400). Tipo próprio para que a transação não seja
 * revertida e o registro de auditoria da falha permaneça.
 */
public class InvalidMfaCodeException extends IllegalArgumentException {
    public InvalidMfaCodeException() {
        super("Código MFA inválido");
    }
}
