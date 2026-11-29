package com.uniflow.backend.common.port;

import java.util.UUID;

public interface AuditPort {
    void record(UUID schoolId, UUID actorId, String action, String entityType, UUID entityId,
                String ip, String userAgent, String metadata);
}
