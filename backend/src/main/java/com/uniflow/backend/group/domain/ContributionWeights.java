package com.uniflow.backend.group.domain;

import java.math.BigDecimal;

public record ContributionWeights(
        BigDecimal acceptedEffort,
        BigDecimal deliverables,
        BigDecimal peerReview,
        BigDecimal teacherEvaluation
) {
    public ContributionWeights {
        if (acceptedEffort == null || deliverables == null || peerReview == null || teacherEvaluation == null
                || acceptedEffort.signum() <= 0 || deliverables.signum() <= 0
                || peerReview.signum() <= 0 || teacherEvaluation.signum() <= 0) {
            throw new IllegalArgumentException("Contribution weights must all be positive");
        }
    }
}
