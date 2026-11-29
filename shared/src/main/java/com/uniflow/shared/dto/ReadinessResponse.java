package com.uniflow.shared.dto;

import java.math.BigDecimal;
import java.util.List;

public record ReadinessResponse(
        BigDecimal score,
        String label,
        BigDecimal quizPerformance,
        BigDecimal topicCoverage,
        BigDecimal recency,
        BigDecimal exerciseCompletion,
        BigDecimal revisionActivity,
        List<String> weakTopics,
        boolean estimate
) {
    public ReadinessResponse {
        weakTopics = weakTopics == null ? List.of() : List.copyOf(weakTopics);
    }
}
