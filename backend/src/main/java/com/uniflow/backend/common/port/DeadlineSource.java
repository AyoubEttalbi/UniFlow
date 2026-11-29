package com.uniflow.backend.common.port;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface DeadlineSource {
    List<DeadlineCandidate> findUpcoming(Instant now, Duration horizon);

    record DeadlineCandidate(
            UUID activityId,
            UUID schoolId,
            UUID moduleId,
            String moduleCode,
            String activityType,
            String title,
            Instant dueAt,
            List<UUID> studentIds
    ) {
        public DeadlineCandidate {
            studentIds = studentIds == null ? List.of() : List.copyOf(studentIds);
        }
    }
}
