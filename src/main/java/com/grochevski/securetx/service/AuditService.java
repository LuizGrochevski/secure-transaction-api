package com.grochevski.securetx.service;

import com.grochevski.securetx.domain.AuditLog;
import com.grochevski.securetx.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuditService {
    private final AuditLogRepository repo;

    /**
     * Grava em transação própria: o registro permanece mesmo que a operação auditada
     * termine em exceção e seja revertida.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(Long userId, String action, String resource, String details, String ip) {
        repo.save(AuditLog.builder()
                .userId(userId)
                .action(action)
                .resource(resource)
                .details(details)
                .ipAddress(ip)
                .build());
    }
}
