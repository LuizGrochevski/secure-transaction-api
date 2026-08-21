package com.grochevski.securetx.service;

import com.grochevski.securetx.domain.AuditLog;
import com.grochevski.securetx.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuditService {
    private final AuditLogRepository repo;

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
