package com.uniflow.backend.activity.application;

import com.uniflow.shared.dto.StudyDay;
import com.uniflow.shared.dto.StudyPlanCollision;
import com.uniflow.shared.dto.StudyPlanItem;
import com.uniflow.shared.dto.StudyPlanResponse;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Component
public class StudyScheduler {

    public StudyPlanResponse plan(List<PlanInput> inputs, Instant now, LocalDate startDate,
                                  int requestedDays, BigDecimal dailyCapacity) {
        int days = Math.min(Math.max(requestedDays, 1), 31);
        BigDecimal capacity = dailyCapacity == null || dailyCapacity.signum() <= 0
                ? BigDecimal.ONE
                : dailyCapacity.setScale(2, RoundingMode.HALF_UP);
        LocalDate lastDate = startDate.plusDays(days - 1L);

        List<MutableDay> mutableDays = new ArrayList<>();
        for (int index = 0; index < days; index++) {
            mutableDays.add(new MutableDay(startDate.plusDays(index), capacity));
        }

        List<PlanInput> sorted = inputs == null ? List.of() : inputs.stream()
                .filter(input -> input.remainingHours() != null && input.remainingHours().signum() > 0)
                .sorted(Comparator
                        .comparing(PlanInput::manualPriority, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Comparator.comparingDouble(this::priorityScore).reversed())
                        .thenComparing(input -> input.dueAt(), Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(input -> input.title(), String.CASE_INSENSITIVE_ORDER))
                .toList();

        BigDecimal totalRequired = sorted.stream()
                .filter(input -> input.dueAt() == null || !input.dueAt().isBefore(now))
                .map(PlanInput::remainingHours)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        List<StudyPlanCollision> collisions = new ArrayList<>();

        for (PlanInput input : sorted) {
            BigDecimal remaining = input.remainingHours().setScale(2, RoundingMode.HALF_UP);
            double priority = priorityScore(input);
            LocalDate dueDate = dueDate(input, lastDate);
            boolean beyondHorizon = input.dueAt() != null
                    && input.dueAt().atZone(ZoneOffset.UTC).toLocalDate().isAfter(lastDate);
            if (input.dueAt() != null && input.dueAt().isBefore(now)) {
                collisions.add(new StudyPlanCollision(input.activityId(), input.title(), "PAST_DUE", remaining));
                continue;
            }
            int index = 0;
            while (remaining.signum() > 0 && index < days) {
                LocalDate date = startDate.plusDays(index);
                if (date.isAfter(dueDate)) {
                    break;
                }
                MutableDay day = mutableDays.get(index);
                BigDecimal free = capacity.subtract(day.plannedHours);
                if (free.signum() <= 0) {
                    index++;
                    continue;
                }
                BigDecimal allocated = remaining.min(free).setScale(2, RoundingMode.HALF_UP);
                day.items.add(new StudyPlanItem(
                        input.activityId(), input.title(), input.moduleCode(), allocated, priority, input.dueAt()));
                day.plannedHours = day.plannedHours.add(allocated).setScale(2, RoundingMode.HALF_UP);
                remaining = remaining.subtract(allocated).setScale(2, RoundingMode.HALF_UP);
                index++;
            }
            if (remaining.signum() > 0) {
                String reason = beyondHorizon ? "BEYOND_HORIZON" : "CAPACITY";
                collisions.add(new StudyPlanCollision(input.activityId(), input.title(), reason, remaining));
            }
        }

        List<StudyDay> dayResponses = mutableDays.stream()
                .map(day -> new StudyDay(day.date, capacity, day.plannedHours, List.copyOf(day.items)))
                .toList();
        BigDecimal totalPlanned = dayResponses.stream()
                .map(StudyDay::plannedHours)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new StudyPlanResponse(dayResponses, List.copyOf(collisions),
                totalPlanned.setScale(2, RoundingMode.HALF_UP),
                totalRequired.setScale(2, RoundingMode.HALF_UP), startDate, days);
    }

    private LocalDate dueDate(PlanInput input, LocalDate lastDate) {
        if (input.dueAt() == null) {
            return lastDate;
        }
        LocalDate date = input.dueAt().atZone(ZoneOffset.UTC).toLocalDate();
        return date.isAfter(lastDate) ? lastDate : date;
    }

    private double priorityScore(PlanInput input) {
        double weight = input.weight() == null || input.weight().signum() <= 0
                ? 1.0
                : input.weight().doubleValue();
        double remaining = Math.max(input.remainingHours().doubleValue(), 0.5);
        return weight * (1.0 / Math.max(input.daysUntilDue(), 1)) / remaining;
    }

    public record PlanInput(
            UUID activityId,
            String moduleCode,
            String title,
            Instant dueAt,
            BigDecimal remainingHours,
            BigDecimal weight,
            Integer manualPriority,
            int daysUntilDue
    ) {
    }

    private static final class MutableDay {
        private final LocalDate date;
        private final List<StudyPlanItem> items = new ArrayList<>();
        private BigDecimal plannedHours = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        private MutableDay(LocalDate date, BigDecimal capacity) {
            this.date = date;
        }
    }
}
