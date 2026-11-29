package com.uniflow.shared.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record GradeResponse(
        UUID id,
        UUID moduleId,
        UUID studentId,
        UUID activityId,
        BigDecimal score,
        BigDecimal maxScore,
        String source,
        Instant publishedAt
) {
}
