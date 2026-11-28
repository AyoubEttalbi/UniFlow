package com.uniflow.shared.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CalendarEvent(
        UUID activityId,
        String title,
        String type,
        String moduleCode,
        String moduleName,
        Instant startsAt,
        Instant dueAt,
        String status,
        String completionStatus,
        BigDecimal remainingHours
) {
}
