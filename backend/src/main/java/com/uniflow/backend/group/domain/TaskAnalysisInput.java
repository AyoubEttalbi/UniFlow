package com.uniflow.backend.group.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TaskAnalysisInput(
        UUID taskId,
        UUID assigneeMemberId,
        TaskStatus status,
        BigDecimal estimatedHours,
        BigDecimal weight,
        Instant dueAt,
        Instant approvedAt,
        UUID blockedByTaskId,
        boolean milestone
) {
    public static TaskAnalysisInput from(Task task) {
        return new TaskAnalysisInput(
                task.getId(),
                task.getAssigneeMemberId(),
                task.getStatus(),
                task.getEstimatedHours(),
                task.getWeight(),
                task.getDueAt(),
                task.getApprovedAt(),
                task.getBlockedByTaskId(),
                task.isMilestone());
    }
}
