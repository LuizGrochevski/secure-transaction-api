package com.grochevski.securetx.exception;

/** Operação válida, mas incompatível com o estado atual do recurso (HTTP 409). */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
