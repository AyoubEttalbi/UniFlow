package com.uniflow.shared.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record StudyPlanItem(
        UUID activityId,
        String title,
        String moduleCode,
        BigDecimal hours,
        double priorityScore,
        Instant dueAt
) {
}
