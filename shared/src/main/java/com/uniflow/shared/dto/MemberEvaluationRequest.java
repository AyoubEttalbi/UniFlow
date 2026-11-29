package com.uniflow.shared.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.UUID;

public record MemberEvaluationRequest(
        @NotNull UUID memberId,
        @NotNull BigDecimal score,
        BigDecimal maxScore,
        String feedback
) {
}
