package com.uniflow.shared.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TaskRequest(
        String title,
        String description,
        UUID assigneeMemberId,
        String status,
        Integer progressPercent,
        BigDecimal weight,
        BigDecimal estimatedHours,
        Instant dueAt,
        Boolean milestone,
        UUID blockedByTaskId,
        Long version
) {
}
