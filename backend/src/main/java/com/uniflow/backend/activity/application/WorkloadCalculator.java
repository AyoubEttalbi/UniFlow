package com.uniflow.backend.activity.application;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Component
public class WorkloadCalculator {

    public static final BigDecimal HIGH_WORKLOAD_THRESHOLD = new BigDecimal("4.0");
    private static final int NO_DEADLINE_DAYS = 30;

    public WorkloadSummary calculate(List<WorkloadInput> inputs, Instant now) {
        List<CalculatedItem> items = new ArrayList<>();
        for (WorkloadInput input : inputs) {
            if (input.remainingHours() == null || input.remainingHours().signum() <= 0) {
                continue;
            }
            int daysUntilDue = daysUntilDue(input.dueAt(), now);
            items.add(new CalculatedItem(input, daysUntilDue, priorityScore(input, daysUntilDue), BigDecimal.ZERO));
        }

        items.sort(Comparator
                .comparing(
                        (CalculatedItem item) -> item.input().manualPriority(),
                        Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(
                        Comparator.comparingDouble(CalculatedItem::priorityScore).reversed())
                .thenComparing(
                        item -> item.input().dueAt(),
                        Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(item -> item.input().title(), String.CASE_INSENSITIVE_ORDER));

        BigDecimal totalRemaining = items.stream()
                .map(item -> item.input().remainingHours())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int farthestDeadlineDays = items.stream()
                .filter(item -> item.input().dueAt() != null)
                .mapToInt(CalculatedItem::daysUntilDue)
                .max()
                .orElse(1);
        farthestDeadlineDays = Math.max(farthestDeadlineDays, 1);

        BigDecimal recommendedDaily = totalRemaining.signum() == 0
                ? BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP)
                : totalRemaining.divide(BigDecimal.valueOf(farthestDeadlineDays), 1, RoundingMode.HALF_UP);

        List<CalculatedItem> planned = allocateToday(items, recommendedDaily);

        return new WorkloadSummary(
                totalRemaining.setScale(2, RoundingMode.HALF_UP),
                recommendedDaily,
                recommendedDaily.compareTo(HIGH_WORKLOAD_THRESHOLD) > 0,
                farthestDeadlineDays,
                planned
        );
    }

    private List<CalculatedItem> allocateToday(List<CalculatedItem> items, BigDecimal dailyBudget) {
        List<CalculatedItem> planned = new ArrayList<>();
        BigDecimal budget = dailyBudget;
        for (CalculatedItem item : items) {
            BigDecimal suggested = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            if (budget.signum() > 0) {
                suggested = item.input().remainingHours().min(budget).setScale(2, RoundingMode.HALF_UP);
                budget = budget.subtract(suggested);
            }
            planned.add(new CalculatedItem(item.input(), item.daysUntilDue(), item.priorityScore(), suggested));
        }
        return planned;
    }

    private int daysUntilDue(Instant dueAt, Instant now) {
        if (dueAt == null) {
            return NO_DEADLINE_DAYS;
        }
        long seconds = Duration.between(now, dueAt).getSeconds();
        if (seconds <= 0) {
            return 0;
        }
        return (int) Math.ceil(seconds / 86400.0);
    }

    private double priorityScore(WorkloadInput input, int daysUntilDue) {
        double urgency = daysUntilDue <= 0 ? 2.0 : 1.0 / daysUntilDue;
        double weight = input.weight() == null || input.weight().signum() <= 0
                ? 1.0
                : input.weight().doubleValue();
        double remaining = Math.max(input.remainingHours().doubleValue(), 0.5);
        return weight * urgency / remaining;
    }

    public record WorkloadInput(
            UUID activityId,
            String title,
            UUID moduleId,
            String moduleCode,
            String moduleName,
            String type,
            Instant dueAt,
            BigDecimal estimatedHours,
            BigDecimal weight,
            Integer manualPriority,
            String completionStatus,
            BigDecimal remainingHours
    ) {
    }

    public record CalculatedItem(
            WorkloadInput input,
            int daysUntilDue,
            double priorityScore,
            BigDecimal suggestedHoursToday
    ) {
    }

    public record WorkloadSummary(
            BigDecimal totalRemainingHours,
            BigDecimal recommendedDailyHours,
            boolean highWorkload,
            int farthestDeadlineDays,
            List<CalculatedItem> items
    ) {
        public WorkloadSummary {
            items = items == null ? List.of() : List.copyOf(items);
        }
    }
}
