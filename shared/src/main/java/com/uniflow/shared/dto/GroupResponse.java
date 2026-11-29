package com.uniflow.shared.dto;

import java.time.Instant;
import java.util.UUID;

public record GroupResponse(
        UUID id,
        UUID activityId,
        UUID moduleId,
        String name,
        String inviteCode,
        String status,
        UUID leaderId,
        int memberCount,
        Instant inviteCodeExpiresAt,
        Instant createdAt
) {
}
