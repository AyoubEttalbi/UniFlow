package com.uniflow.backend.group.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class RiskPredictor {

    private static final int VELOCITY_WINDOW_DAYS = 7;

    public Result predict(
            UUID groupId,
            List<TaskAnalysisInput> tasks,
            Instant now,
            Instant projectDeadline,
            Instant groupCreatedAt,
            Instant lastActivityAt
    ) {
        List<TaskAnalysisInput> work = tasks == null ? List.of() : tasks;
        BigDecimal approvedRecent = work.stream()
                .filter(task -> task.approvedAt() != null)
                .filter(task -> !task.approvedAt().isBefore(now.minus(Duration.ofDays(VELOCITY_WINDOW_DAYS))))
                .filter(task -> !task.approvedAt().isAfter(now))
                .map(task -> safe(task.estimatedHours()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal velocity = approvedRecent.divide(
                BigDecimal.valueOf(VELOCITY_WINDOW_DAYS), 4, RoundingMode.HALF_UP);
        BigDecimal remaining = work.stream()
                .filter(task -> task.status() != TaskStatus.APPROVED)
                .map(task -> safe(task.estimatedHours()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Instant projectedFinish = null;
        String status;
        String explanation;
        if (remaining.signum() == 0) {
            status = "ON_TRACK";
            projectedFinish = now;
            explanation = "All work is approved, so the group is on track.";
        } else if (approvedRecent.signum() > 0) {
            long days = remaining.multiply(BigDecimal.valueOf(VELOCITY_WINDOW_DAYS))
                    .divide(approvedRecent, 0, RoundingMode.CEILING).longValueExact();
            projectedFinish = now.plus(Duration.ofDays(days));
            if (projectDeadline == null || !projectedFinish.isAfter(projectDeadline)) {
                status = "ON_TRACK";
            } else if (projectedFinish.isBefore(projectDeadline.plus(Duration.ofDays(3)))
                    || projectedFinish.equals(projectDeadline.plus(Duration.ofDays(3)))) {
                status = "AT_RISK";
            } else {
                status = "BEHIND";
            }
            explanation = "At " + velocity.toPlainString() + " hours per day, " + remaining.toPlainString()
                    + " hours of work remain and finish on " + projectedFinish + ".";
        } else {
            boolean overdue = work.stream()
                    .filter(task -> task.status() != TaskStatus.APPROVED)
                    .anyMatch(task -> task.dueAt() != null && task.dueAt().isBefore(now));
            boolean deadlineClose = projectDeadline != null
                    && !projectDeadline.isAfter(now.plus(Duration.ofDays(3)));
            boolean startedRecently = groupCreatedAt != null
                    && Duration.between(groupCreatedAt, now).toDays() < VELOCITY_WINDOW_DAYS
                    && lastActivityAt != null
                    && !lastActivityAt.isBefore(now.minus(Duration.ofDays(3)));
            if ((projectDeadline != null && now.isAfter(projectDeadline)) || overdue || deadlineClose) {
                status = "BEHIND";
            } else if (startedRecently && !overdue) {
                status = "ON_TRACK";
            } else {
                status = "AT_RISK";
            }
            explanation = "No task has been approved in the last seven days, so the finish date cannot be projected.";
        }

        int daysLate = 0;
        if (remaining.signum() > 0 && projectedFinish != null && projectDeadline != null
                && projectedFinish.isAfter(projectDeadline)) {
            double millis = Duration.between(projectDeadline, projectedFinish).toMillis();
            daysLate = (int) Math.ceil(millis / 86_400_000.0);
        }
        return new Result(groupId, status, velocity, remaining, projectedFinish, projectDeadline,
                daysLate, explanation);
    }

    private BigDecimal safe(BigDecimal source) {
        return source == null || source.signum() < 0 ? BigDecimal.ZERO : source;
    }

    public record Result(
            UUID groupId,
            String status,
            BigDecimal velocityHoursPerDay,
            BigDecimal remainingEffortHours,
            Instant projectedFinish,
            Instant deadline,
            int daysLate,
            String explanation
    ) {
    }
}
