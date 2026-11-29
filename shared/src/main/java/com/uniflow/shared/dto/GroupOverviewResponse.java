package com.uniflow.shared.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record GroupOverviewResponse(
        UUID groupId,
        String name,
        int memberCount,
        BigDecimal studentProgress,
        BigDecimal approvedProgress,
        int overdueTasks,
        int blockedTasks,
        Instant lastActivityAt,
        boolean atRisk
) {
}
