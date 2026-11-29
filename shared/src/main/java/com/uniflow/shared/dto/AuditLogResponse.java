package com.uniflow.shared.dto;

import java.time.Instant;
import java.util.UUID;

public record AuditLogResponse(
        Long id,
        UUID schoolId,
        UUID actorId,
        String action,
        String entityType,
        UUID entityId,
        Instant createdAt
) {
}
