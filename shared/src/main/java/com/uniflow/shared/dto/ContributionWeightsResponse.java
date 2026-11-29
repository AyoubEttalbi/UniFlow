package com.uniflow.shared.dto;

import java.math.BigDecimal;

public record ContributionWeightsResponse(
        BigDecimal acceptedEffort,
        BigDecimal deliverables,
        BigDecimal peerReview,
        BigDecimal teacherEvaluation
) {
}
