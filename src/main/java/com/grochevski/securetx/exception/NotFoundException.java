package com.grochevski.securetx.exception;

/** Recurso inexistente ou não visível para o usuário (HTTP 404). */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
