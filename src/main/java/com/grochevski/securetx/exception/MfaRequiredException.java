package com.grochevski.securetx.exception;

/**
 * Transferência que exige MFA pedida por quem não o ativou (HTTP 409). Tipo próprio
 * para que a transação não seja revertida e o bloqueio fique auditado.
 */
public class MfaRequiredException extends ConflictException {
    public MfaRequiredException() {
        super("Ative o MFA para transferências a partir de R$ 500,00");
    }
}
