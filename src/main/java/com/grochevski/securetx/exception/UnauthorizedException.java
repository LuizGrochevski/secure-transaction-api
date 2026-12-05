package com.grochevski.securetx.exception;

/** Credenciais ausentes ou inválidas (HTTP 401). */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
