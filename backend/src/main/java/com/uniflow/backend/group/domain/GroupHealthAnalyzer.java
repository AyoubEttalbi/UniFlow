package com.uniflow.backend.group.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class GroupHealthAnalyzer {

    private static final BigDecimal IMBALANCE_THRESHOLD = new BigDecimal("0.60");
    private static final BigDecimal LOW_PROGRESS = new BigDecimal("0.50");

    public Result analyze(
            UUID groupId,
            List<TaskAnalysisInput> tasks,
            List<UUID> activeMemberIds,
            Map<UUID, String> memberLabels,
            Map<UUID, Instant> lastActivityByMember,
            BigDecimal studentProgress,
            Instant now,
            Instant projectDeadline,
            int inactivityDays
    ) {
        List<TaskAnalysisInput> work = tasks == null ? List.of() : tasks;
        List<Flag> flags = new ArrayList<>();

        long overdue = work.stream()
                .filter(task -> task.status() != TaskStatus.APPROVED)
                .filter(task -> task.dueAt() != null && task.dueAt().isBefore(now))
                .count();
        if (overdue > 0) {
            flags.add(new Flag("OVERDUE_TASKS", "Overdue work",
                    overdue + " task" + (overdue == 1 ? " is" : "s are") + " past the deadline."));
        }

        long blocked = work.stream()
                .filter(task -> task.status() != TaskStatus.APPROVED)
                .filter(task -> task.blockedByTaskId() != null)
                .count();
        if (blocked > 0) {
            flags.add(new Flag("BLOCKED_TASKS", "Blocked work",
                    blocked + " task" + (blocked == 1 ? " is" : "s are") + " waiting on another task."));
        }

        Instant since = now.minus(Duration.ofDays(inactivityDays));
        long inactive = activeMemberIds.stream()
                .filter(memberId -> {
                    Instant last = lastActivityByMember.get(memberId);
                    return last == null || last.isBefore(since);
                })
                .count();
        if (inactive > 0) {
            flags.add(new Flag("INACTIVE_MEMBER", "Inactive member",
                    inactive + " member" + (inactive == 1 ? " has" : "s have")
                            + " not contributed in " + inactivityDays + " days."));
        }

        Map<UUID, BigDecimal> effortByMember = new LinkedHashMap<>();
        for (UUID memberId : activeMemberIds) {
            effortByMember.put(memberId, BigDecimal.ZERO);
        }
        for (TaskAnalysisInput task : work) {
            if (task.status() == TaskStatus.APPROVED || task.assigneeMemberId() == null) {
                continue;
            }
            effortByMember.merge(task.assigneeMemberId(), safe(task.estimatedHours()), BigDecimal::add);
        }
        BigDecimal assignedTotal = effortByMember.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (activeMemberIds.size() > 1 && assignedTotal.signum() > 0) {
            Map.Entry<UUID, BigDecimal> heaviest = effortByMember.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .orElseThrow();
            BigDecimal share = heaviest.getValue()
                    .divide(assignedTotal, 8, RoundingMode.HALF_UP);
            if (share.compareTo(IMBALANCE_THRESHOLD) >= 0) {
                String label = memberLabels.getOrDefault(heaviest.getKey(), "A member");
                int percent = share.multiply(BigDecimal.valueOf(100))
                        .setScale(0, RoundingMode.HALF_UP).intValue();
                flags.add(new Flag("WORKLOAD_IMBALANCE", "Uneven workload",
                        label + " holds " + percent + "% of the remaining assigned work."));
            }
        }

        boolean nearTaskDeadline = work.stream()
                .filter(task -> task.status() != TaskStatus.APPROVED)
                .filter(task -> task.dueAt() != null && !task.dueAt().isBefore(now))
                .anyMatch(task -> !task.dueAt().isAfter(now.plus(Duration.ofDays(3))));
        if (nearTaskDeadline) {
            flags.add(new Flag("TASK_DEADLINE_NEAR", "Task deadline close",
                    "At least one open task is due within three days."));
        }

        BigDecimal progress = studentProgress == null ? BigDecimal.ZERO : studentProgress;
        boolean nearProjectDeadline = projectDeadline != null
                && !projectDeadline.isBefore(now)
                && projectDeadline.isBefore(now.plus(Duration.ofDays(3)))
                && progress.compareTo(BigDecimal.ONE) < 0;
        if (nearProjectDeadline) {
            flags.add(new Flag("PROJECT_DEADLINE_NEAR", "Project deadline close",
                    "The project is due within three days and is not fully complete."));
        }

        String severity;
        if (overdue > 0 || blocked > 0
                || (nearProjectDeadline && progress.compareTo(LOW_PROGRESS) < 0)) {
            severity = "ALERT";
        } else if (!flags.isEmpty()) {
            severity = "WATCH";
        } else {
            severity = "OK";
        }
        String explanation = flags.isEmpty()
                ? "No health issues detected."
                : String.join(" ", flags.stream().map(Flag::detail).toList());
        return new Result(groupId, severity, List.copyOf(flags), explanation);
    }

    private BigDecimal safe(BigDecimal source) {
        return source == null || source.signum() < 0 ? BigDecimal.ZERO : source;
    }

    public record Flag(String code, String message, String detail) {
    }

    public record Result(UUID groupId, String severity, List<Flag> flags, String explanation) {
        public Result {
            flags = List.copyOf(flags);
        }
    }
}
