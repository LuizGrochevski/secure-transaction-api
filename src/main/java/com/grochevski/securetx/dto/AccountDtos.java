package com.grochevski.securetx.dto;

import java.math.BigDecimal;

public class AccountDtos {

    public record AccountResponse(String email, String pixKey, BigDecimal balance, boolean mfaEnabled) {}
}
