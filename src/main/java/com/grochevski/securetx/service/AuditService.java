package com.grochevski.securetx.service;

import com.grochevski.securetx.domain.AuditLog;
import com.grochevski.securetx.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuditService {
    private final AuditLogRepository repo;

    /**
     * Grava na transação de quem chama, sem pedir uma segunda conexão ao pool. Caminhos
     * de falha que precisam manter o registro declaram {@code noRollbackFor} e lançam a
     * exceção antes de alterar saldos ou outras entidades.
     */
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
