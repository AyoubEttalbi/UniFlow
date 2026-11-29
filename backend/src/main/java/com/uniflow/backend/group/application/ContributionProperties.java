package com.uniflow.backend.group.application;

import com.uniflow.backend.group.domain.ContributionWeights;
import jakarta.validation.constraints.DecimalMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;

@Validated
@ConfigurationProperties(prefix = "app.contribution")
public record ContributionProperties(
        @DecimalMin("0.0001") BigDecimal acceptedEffort,
        @DecimalMin("0.0001") BigDecimal deliverables,
        @DecimalMin("0.0001") BigDecimal peerReview,
        @DecimalMin("0.0001") BigDecimal teacherEvaluation
) {
    public ContributionWeights toWeights() {
        return new ContributionWeights(acceptedEffort, deliverables, peerReview, teacherEvaluation);
    }
}
