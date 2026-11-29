package com.uniflow.backend.audit.application;

import com.uniflow.backend.audit.domain.AuditLog;
import com.uniflow.backend.audit.infrastructure.AuditLogRepository;
import com.uniflow.backend.common.error.ApiException;
import com.uniflow.backend.common.port.AuditPort;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.shared.dto.AuditLogResponse;
import com.uniflow.shared.dto.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.InetAddress;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

@Service
public class AuditService implements AuditPort {

    private final AuditLogRepository auditLogRepository;
    private final Clock clock;

    public AuditService(AuditLogRepository auditLogRepository, Clock clock) {
        this.auditLogRepository = auditLogRepository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void record(UUID schoolId, UUID actorId, String action, String entityType, UUID entityId,
                       String ip, String userAgent, String metadata) {
        if (action == null || action.isBlank()) {
            return;
        }
        auditLogRepository.save(new AuditLog(
                schoolId, actorId, truncate(action, 80), truncate(entityType, 40), entityId,
                validIp(ip), userAgent, metadata, clock.instant()));
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> list(SecurityPrincipal principal, int page, int size) {
        if (!principal.hasRole("ADMIN")) {
            throw ApiException.forbidden("ACCESS_DENIED", "Only administrators can review audit logs");
        }
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<AuditLog> logs = auditLogRepository.findAllBySchoolIdOrderByCreatedAtDesc(
                principal.schoolId(), PageRequest.of(safePage, safeSize));
        List<AuditLogResponse> content = logs.getContent().stream()
                .map(log -> new AuditLogResponse(
                        log.getId(), log.getSchoolId(), log.getActorId(), log.getAction(),
                        log.getEntityType(), log.getEntityId(), log.getCreatedAt()))
                .toList();
        return new PageResponse<>(content, logs.getNumber(), logs.getSize(),
                logs.getTotalElements(), logs.getTotalPages());
    }

    private static String validIp(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return InetAddress.getByName(value).getHostAddress();
        } catch (Exception exception) {
            return null;
        }
    }

    private static String truncate(String value, int maxLength) {
        return value == null ? null : value.substring(0, Math.min(value.length(), maxLength));
    }
}
