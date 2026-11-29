package com.uniflow.backend.group.application;

import com.uniflow.backend.group.domain.ContributionWeights;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "app.contribution")
public record ContributionProperties(
        BigDecimal acceptedEffort,
        BigDecimal deliverables,
        BigDecimal peerReview,
        BigDecimal teacherEvaluation
) {
    public ContributionWeights toWeights() {
        return new ContributionWeights(acceptedEffort, deliverables, peerReview, teacherEvaluation);
    }
}
