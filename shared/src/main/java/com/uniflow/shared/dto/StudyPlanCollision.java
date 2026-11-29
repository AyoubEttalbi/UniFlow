package com.uniflow.shared.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record StudyPlanCollision(
        UUID activityId,
        String title,
        String reason,
        BigDecimal unplannedHours
) {
}
