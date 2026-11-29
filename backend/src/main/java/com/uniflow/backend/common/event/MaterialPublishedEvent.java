package com.uniflow.backend.common.event;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record MaterialPublishedEvent(
        UUID schoolId,
        UUID moduleId,
        UUID materialId,
        String title,
        List<UUID> studentIds,
        Instant publishedAt
) {
    public MaterialPublishedEvent {
        studentIds = List.copyOf(studentIds);
    }
}
