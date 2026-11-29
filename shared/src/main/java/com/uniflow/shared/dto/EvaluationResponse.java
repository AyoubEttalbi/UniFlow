package com.uniflow.shared.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record EvaluationResponse(
        UUID id,
        UUID submissionId,
        UUID groupId,
        UUID memberId,
        UUID evaluatorId,
        BigDecimal score,
        BigDecimal maxScore,
        String feedback,
        Instant evaluatedAt
) {
}
