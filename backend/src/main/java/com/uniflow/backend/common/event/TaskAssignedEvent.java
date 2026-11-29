package com.uniflow.backend.common.event;

import java.time.Instant;
import java.util.UUID;

public record TaskAssignedEvent(
        UUID schoolId,
        UUID taskId,
        UUID groupId,
        String taskTitle,
        UUID assigneeId,
        Instant dueAt,
        Instant publishedAt
) {
}
