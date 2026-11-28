package com.uniflow.shared.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record WorkloadItem(
        UUID activityId,
        String title,
        UUID moduleId,
        String moduleCode,
        String moduleName,
        String type,
        Instant dueAt,
        BigDecimal estimatedHours,
        BigDecimal remainingHours,
        int daysUntilDue,
        double priorityScore,
        Integer manualPriority,
        BigDecimal suggestedHoursToday
) {
}
