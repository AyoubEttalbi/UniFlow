package com.uniflow.shared.dto;

import java.time.Instant;
import java.util.UUID;

public record MaterialResponse(
        UUID id,
        UUID moduleId,
        UUID activityId,
        String title,
        String type,
        String visibility,
        String status,
        int currentVersionNo,
        Instant createdAt
) {
}
