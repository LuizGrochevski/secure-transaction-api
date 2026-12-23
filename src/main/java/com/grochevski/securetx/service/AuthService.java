package com.grochevski.securetx.service;

import com.grochevski.securetx.domain.Account;
import com.grochevski.securetx.domain.User;
import com.grochevski.securetx.dto.AuthDtos.*;
import com.grochevski.securetx.exception.ConflictException;
import com.grochevski.securetx.exception.UnauthorizedException;
import com.grochevski.securetx.repository.AccountRepository;
import com.grochevski.securetx.repository.UserRepository;
import com.grochevski.securetx.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String INVALID_CREDENTIALS = "E-mail ou senha inválidos";

    /** O BCrypt só considera os primeiros 72 bytes (CVE-2025-22228). */
    private static final int BCRYPT_MAX_BYTES = 72;

    private final UserRepository userRepo;
    private final AccountRepository accountRepo;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;
    private final AuditService auditService;

    @Transactional
    public TokenResponse register(RegisterRequest req, String ip) {
        // @Size conta caracteres; letras acentuadas e emojis ocupam mais de 1 byte
        if (req.password().getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw new IllegalArgumentException("password: deve ter no máximo 72 bytes");
        }
        if (userRepo.existsByEmail(req.email())) {
            throw new ConflictException("E-mail já cadastrado");
        }
        User user = User.builder()
                .email(req.email())
                .passwordHash(encoder.encode(req.password()))
                .mfaEnabled(false)
                .build();
        user = userRepo.save(user);

        accountRepo.save(Account.builder()
                .user(user)
                .balance(new BigDecimal("1000.00"))
                .pixKey(UUID.randomUUID().toString().substring(0, 8))
                .build());

        auditService.log(user.getId(), "REGISTER", "user", req.email(), ip);
        return tokens(user);
    }

    public TokenResponse login(LoginRequest req, String ip) {
        User user = userRepo.findByEmail(req.email())
                .orElseThrow(() -> new UnauthorizedException(INVALID_CREDENTIALS));
        if (!encoder.matches(req.password(), user.getPasswordHash())) {
            auditService.log(null, "LOGIN_FAILED", "user", req.email(), ip);
            throw new UnauthorizedException(INVALID_CREDENTIALS);
        }
        auditService.log(user.getId(), "LOGIN", "user", req.email(), ip);
        return tokens(user);
    }

    private TokenResponse tokens(User user) {
        return new TokenResponse(
                jwtService.generateAccessToken(user.getId(), user.getEmail()),
                jwtService.generateRefreshToken(user.getId(), user.getEmail())
        );
    }
}
