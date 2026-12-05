package com.grochevski.securetx.exception;

/**
 * Saldo insuficiente (HTTP 400). Tipo próprio para que a confirmação de MFA possa
 * marcar a transferência como FAILED sem que a transação seja revertida.
 */
public class InsufficientBalanceException extends IllegalArgumentException {
    public InsufficientBalanceException() {
        super("Saldo insuficiente");
    }
}
