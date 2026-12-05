package com.grochevski.securetx.service;

import com.grochevski.securetx.domain.User;
import com.grochevski.securetx.dto.MfaDtos.MfaSetupResponse;
import com.grochevski.securetx.exception.ConflictException;
import com.grochevski.securetx.exception.InvalidMfaCodeException;
import com.grochevski.securetx.exception.NotFoundException;
import com.grochevski.securetx.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MfaEnrollmentService {

    private final UserRepository userRepo;
    private final MfaService mfaService;
    private final AuditService auditService;

    /**
     * Gera um novo segredo TOTP e o guarda com mfaEnabled=false.
     * Se o MFA já estiver ativo, recusa: quem tivesse só o token JWT poderia trocar o segredo.
     */
    @Transactional
    public MfaSetupResponse setup(Long userId, String ip) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado"));
        if (user.isMfaEnabled()) {
            throw new ConflictException("O MFA já está ativado para esta conta");
        }
        String secret = mfaService.generateSecret();
        user.setMfaSecret(secret);
        userRepo.save(user);
        auditService.log(userId, "MFA_SETUP", "user", null, ip);
        return new MfaSetupResponse(secret, mfaService.buildOtpAuthUri(user.getEmail(), secret));
    }

    @Transactional(noRollbackFor = InvalidMfaCodeException.class)
    public void enable(Long userId, String code, String ip) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado"));
        if (user.isMfaEnabled()) {
            throw new ConflictException("O MFA já está ativado para esta conta");
        }
        if (user.getMfaSecret() == null) {
            throw new ConflictException("Gere o QR Code (POST /mfa/setup) antes de ativar o MFA");
        }
        if (!mfaService.verify(user.getMfaSecret(), code)) {
            auditService.log(userId, "MFA_ENABLE_FAILED", "user", null, ip);
            throw new InvalidMfaCodeException();
        }
        user.setMfaEnabled(true);
        userRepo.save(user);
        auditService.log(userId, "MFA_ENABLED", "user", null, ip);
    }
}
