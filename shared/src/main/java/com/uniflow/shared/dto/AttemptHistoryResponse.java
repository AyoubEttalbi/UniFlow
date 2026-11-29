package com.uniflow.shared.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record AttemptHistoryResponse(
        UUID attemptId,
        UUID quizId,
        String quizTitle,
        Instant startedAt,
        Instant submittedAt,
        BigDecimal score,
        BigDecimal maxScore
) {
}
