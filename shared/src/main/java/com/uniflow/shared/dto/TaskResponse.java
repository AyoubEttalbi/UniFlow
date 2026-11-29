package com.uniflow.shared.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TaskResponse(
        UUID id,
        UUID groupId,
        String title,
        String description,
        UUID assigneeMemberId,
        String status,
        int progressPercent,
        BigDecimal weight,
        BigDecimal estimatedHours,
        Instant dueAt,
        boolean milestone,
        UUID blockedByTaskId,
        long version,
        Instant createdAt,
        Instant updatedAt
) {
}
