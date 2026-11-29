package com.uniflow.backend.common.event;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ActivityPublishedEvent(
        UUID activityId,
        UUID schoolId,
        UUID moduleId,
        String moduleCode,
        String activityType,
        String title,
        Instant dueAt,
        List<UUID> studentIds,
        Instant publishedAt
) {
    public ActivityPublishedEvent {
        studentIds = studentIds == null ? List.of() : List.copyOf(studentIds);
    }
}
