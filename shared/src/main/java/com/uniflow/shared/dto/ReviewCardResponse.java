package com.uniflow.shared.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ReviewCardResponse(
        UUID id,
        UUID questionId,
        String concept,
        BigDecimal easeFactor,
        int intervalDays,
        int repetitions,
        Instant dueAt
) {
}
