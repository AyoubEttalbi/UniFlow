package com.uniflow.backend.exam.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;

public final class Sm2Scheduler {

    private static final BigDecimal MINIMUM_EASE = new BigDecimal("1.30");

    public Result review(BigDecimal easeFactor, int intervalDays, int repetitions, int lapses,
                         int quality, Instant now) {
        if (quality < 0 || quality > 5) {
            throw new IllegalArgumentException("Quality must be between 0 and 5");
        }
        BigDecimal ease = easeFactor == null ? new BigDecimal("2.50") : easeFactor;
        BigDecimal penalty = BigDecimal.valueOf(5 - quality)
                .multiply(BigDecimal.valueOf(0.08)
                        .add(BigDecimal.valueOf(5 - quality).multiply(BigDecimal.valueOf(0.02))));
        ease = ease.add(BigDecimal.valueOf(0.1).subtract(penalty)).setScale(2, RoundingMode.HALF_UP);
        if (ease.compareTo(MINIMUM_EASE) < 0) {
            ease = MINIMUM_EASE;
        }

        int nextRepetitions = repetitions;
        int nextInterval;
        int nextLapses = lapses;
        if (quality < 3) {
            nextRepetitions = 0;
            nextInterval = 1;
            nextLapses++;
        } else if (repetitions == 0) {
            nextRepetitions = 1;
            nextInterval = 1;
        } else if (repetitions == 1) {
            nextRepetitions = 2;
            nextInterval = 6;
        } else {
            nextRepetitions++;
            int rounded = BigDecimal.valueOf(intervalDays)
                    .multiply(ease)
                    .setScale(0, RoundingMode.HALF_UP)
                    .intValue();
            nextInterval = Math.max(1, rounded);
        }
        return new Result(ease, nextInterval, nextRepetitions, nextLapses,
                now.plus(Duration.ofDays(nextInterval)), now);
    }

    public record Result(BigDecimal easeFactor, int intervalDays, int repetitions, int lapses,
                         Instant dueAt, Instant lastReviewedAt) {
    }
}
