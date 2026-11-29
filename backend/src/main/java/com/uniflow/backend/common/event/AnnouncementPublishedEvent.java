package com.uniflow.backend.common.event;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AnnouncementPublishedEvent(
        UUID schoolId,
        UUID moduleId,
        String title,
        String body,
        List<UUID> studentIds,
        Instant publishedAt
) {
    public AnnouncementPublishedEvent {
        studentIds = studentIds == null ? List.of() : List.copyOf(studentIds);
    }
}
