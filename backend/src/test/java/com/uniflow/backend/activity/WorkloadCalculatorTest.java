package com.uniflow.backend.activity;

import com.uniflow.backend.activity.application.WorkloadCalculator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class WorkloadCalculatorTest {

    private final WorkloadCalculator calculator = new WorkloadCalculator();
    private final Instant now = Instant.parse("2026-11-23T08:00:00Z");

    @Test
    void reproducesTheTwentyOneHourExample() {
        List<WorkloadCalculator.WorkloadInput> inputs = List.of(
                input("Network TD", "TD", now.plus(Duration.ofDays(1)), "2", "10", null),
                input("AI TP", "TP", now.plus(Duration.ofDays(2)), "3", "20", null),
                input("Java project", "PROJECT", now.plus(Duration.ofDays(5)), "12", "40", null),
                input("Database revision", "COURSE", now.plus(Duration.ofDays(4)), "4", "10", null)
        );

        WorkloadCalculator.WorkloadSummary summary = calculator.calculate(inputs, now);

        assertThat(summary.totalRemainingHours()).isEqualByComparingTo("21.00");
        assertThat(summary.recommendedDailyHours()).isEqualByComparingTo("4.2");
        assertThat(summary.highWorkload()).isTrue();
        assertThat(summary.farthestDeadlineDays()).isEqualTo(5);
        assertThat(summary.items()).extracting(item -> item.input().title())
                .containsExactly("Network TD", "AI TP", "Java project", "Database revision");
        assertThat(summary.items().get(0).suggestedHoursToday()).isEqualByComparingTo("2.00");
        assertThat(summary.items().get(1).suggestedHoursToday()).isEqualByComparingTo("2.20");
        assertThat(summary.items().get(2).suggestedHoursToday()).isEqualByComparingTo("0.00");
    }

    @Test
    void manualPriorityOverridesTheComputedOrder() {
        List<WorkloadCalculator.WorkloadInput> inputs = List.of(
                input("Urgent by score", "TD", now.plus(Duration.ofDays(1)), "2", "10", null),
                input("Teacher pinned", "PROJECT", now.plus(Duration.ofDays(10)), "8", "5", 5)
        );

        WorkloadCalculator.WorkloadSummary summary = calculator.calculate(inputs, now);

        assertThat(summary.items()).extracting(item -> item.input().title())
                .containsExactly("Teacher pinned", "Urgent by score");
    }

    @Test
    void completedAndZeroRemainingItemsAreExcluded() {
        List<WorkloadCalculator.WorkloadInput> inputs = List.of(
                input("Done", "TD", now.plus(Duration.ofDays(1)), "2", "10", null, "COMPLETED", "0"),
                input("Still open", "TP", now.plus(Duration.ofDays(2)), "3", "10", null)
        );

        WorkloadCalculator.WorkloadSummary summary = calculator.calculate(inputs, now);

        assertThat(summary.totalRemainingHours()).isEqualByComparingTo("3.00");
        assertThat(summary.items()).hasSize(1);
        assertThat(summary.items().get(0).input().title()).isEqualTo("Still open");
    }

    @Test
    void activitiesWithoutDeadlineUseLowUrgencyAndFullEstimate() {
        List<WorkloadCalculator.WorkloadInput> inputs = List.of(
                input("Course reading", "COURSE", null, "3", "10", null)
        );

        WorkloadCalculator.WorkloadSummary summary = calculator.calculate(inputs, now);

        assertThat(summary.totalRemainingHours()).isEqualByComparingTo("3.00");
        assertThat(summary.items().get(0).daysUntilDue()).isEqualTo(30);
        assertThat(summary.highWorkload()).isFalse();
    }

    private WorkloadCalculator.WorkloadInput input(
            String title,
            String type,
            Instant dueAt,
            String hours,
            String weight,
            Integer manualPriority
    ) {
        return input(title, type, dueAt, hours, weight, manualPriority, null, hours);
    }

    private WorkloadCalculator.WorkloadInput input(
            String title,
            String type,
            Instant dueAt,
            String hours,
            String weight,
            Integer manualPriority,
            String completionStatus,
            String remaining
    ) {
        return new WorkloadCalculator.WorkloadInput(
                UUID.randomUUID(),
                title,
                UUID.randomUUID(),
                "MOD",
                "Module",
                type,
                dueAt,
                new BigDecimal(hours),
                new BigDecimal(weight),
                manualPriority,
                completionStatus,
                new BigDecimal(remaining)
        );
    }
    @Test
    void overdueItemsUseTheSameUrgencyAsDueToday() {
        Instant now = Instant.parse("2026-11-29T12:00:00Z");
        WorkloadCalculator.WorkloadInput overdue = input(
                "Overdue", "TD", now.minus(2, ChronoUnit.DAYS), "2", "10", null);
        WorkloadCalculator.WorkloadInput dueToday = input(
                "Due today", "TD", now, "2", "20", null);

        WorkloadCalculator.WorkloadSummary summary = calculator.calculate(List.of(overdue, dueToday), now);

        assertThat(summary.items()).extracting(item -> item.input().title())
                .containsExactly("Due today", "Overdue");
        assertThat(summary.items().get(0).priorityScore())
                .isEqualTo(summary.items().get(1).priorityScore() * 2.0);
    }

}
