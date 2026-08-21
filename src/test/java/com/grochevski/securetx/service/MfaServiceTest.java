package com.grochevski.securetx.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MfaServiceTest {

    private final MfaService mfaService = new MfaService();

    @Test
    void generateSecretReturnsNonNull() {
        String secret = mfaService.generateSecret();
        assertNotNull(secret);
        assertFalse(secret.isBlank());
    }

    @Test
    void verifyNullSecretReturnsFalse() {
        assertFalse(mfaService.verify(null, "123456"));
    }

    @Test
    void verifyWrongCodeReturnsFalse() {
        String secret = mfaService.generateSecret();
        assertFalse(mfaService.verify(secret, "000000"));
    }
}
