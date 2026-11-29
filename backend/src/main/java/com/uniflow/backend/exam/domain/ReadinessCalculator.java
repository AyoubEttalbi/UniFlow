package com.uniflow.backend.exam.domain;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public final class ReadinessCalculator {

    private static final BigDecimal QUIZ_WEIGHT = new BigDecimal("0.35");
    private static final BigDecimal COVERAGE_WEIGHT = new BigDecimal("0.20");
    private static final BigDecimal RECENCY_WEIGHT = new BigDecimal("0.20");
    private static final BigDecimal EXERCISE_WEIGHT = new BigDecimal("0.15");
    private static final BigDecimal REVISION_WEIGHT = new BigDecimal("0.10");

    public BigDecimal calculate(BigDecimal quizPerformance, BigDecimal topicCoverage, BigDecimal recency,
                                BigDecimal exerciseCompletion, BigDecimal revisionActivity) {
        return quizPerformance().multiply(safe(quizPerformance))
                .add(COVERAGE_WEIGHT.multiply(safe(topicCoverage)))
                .add(RECENCY_WEIGHT.multiply(safe(recency)))
                .add(EXERCISE_WEIGHT.multiply(safe(exerciseCompletion)))
                .add(REVISION_WEIGHT.multiply(safe(revisionActivity)))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal quizPerformance() {
        return QUIZ_WEIGHT;
    }

    private BigDecimal safe(BigDecimal value) {
        if (value == null || value.signum() < 0) {
            return BigDecimal.ZERO;
        }
        return value.compareTo(BigDecimal.valueOf(100)) > 0 ? BigDecimal.valueOf(100) : value;
    }
}
