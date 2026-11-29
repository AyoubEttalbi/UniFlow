package com.uniflow.shared.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record StudyPlanResponse(
        List<StudyDay> days,
        List<StudyPlanCollision> collisions,
        java.math.BigDecimal totalPlannedHours,
        java.math.BigDecimal totalRequiredHours,
        java.time.LocalDate startDate,
        int daysRequested
) {
    public StudyPlanResponse {
        days = days == null ? List.of() : List.copyOf(days);
        collisions = collisions == null ? List.of() : List.copyOf(collisions);
    }
}
