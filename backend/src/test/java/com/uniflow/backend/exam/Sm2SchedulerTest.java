package com.uniflow.backend.exam;

import com.uniflow.backend.exam.domain.Sm2Scheduler;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class Sm2SchedulerTest {

    private static final Instant NOW = Instant.parse("2026-11-29T12:00:00Z");
    private final Sm2Scheduler scheduler = new Sm2Scheduler();

    @Test
    void firstGoodReviewSchedulesOneDay() {
        Sm2Scheduler.Result result = scheduler.review(new BigDecimal("2.50"), 0, 0, 0, 5, NOW);

        assertThat(result.easeFactor()).isEqualByComparingTo("2.60");
        assertThat(result.intervalDays()).isEqualTo(1);
        assertThat(result.repetitions()).isEqualTo(1);
        assertThat(result.dueAt()).isEqualTo(NOW.plusSeconds(86400));
    }

    @Test
    void secondGoodReviewSchedulesSixDays() {
        Sm2Scheduler.Result result = scheduler.review(new BigDecimal("2.60"), 1, 1, 0, 4, NOW);

        assertThat(result.intervalDays()).isEqualTo(6);
        assertThat(result.repetitions()).isEqualTo(2);
    }

    @Test
    void failedReviewResetsAndCountsLapse() {
        Sm2Scheduler.Result result = scheduler.review(new BigDecimal("2.50"), 6, 2, 0, 1, NOW);

        assertThat(result.repetitions()).isZero();
        assertThat(result.intervalDays()).isEqualTo(1);
        assertThat(result.lapses()).isEqualTo(1);
        assertThat(result.easeFactor()).isEqualByComparingTo("1.96");
    }

    @Test
    void easeFactorNeverDropsBelowOnePointThree() {
        Sm2Scheduler.Result result = scheduler.review(new BigDecimal("1.31"), 6, 2, 0, 0, NOW);

        assertThat(result.easeFactor()).isEqualByComparingTo("1.30");
    }

    @Test
    void rejectsInvalidQuality() {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> scheduler.review(new BigDecimal("2.50"), 0, 0, 0, 6, NOW));
    }
}
