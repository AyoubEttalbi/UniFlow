package com.uniflow.backend.activity.application;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProjectCatalog {

    Optional<ProjectInfo> findProject(UUID schoolId, UUID activityId);

    List<ProjectInfo> findProjects(UUID schoolId, Collection<UUID> activityIds);

    record ProjectInfo(
            UUID id,
            UUID schoolId,
            UUID moduleId,
            String status,
            Instant dueAt,
            boolean allowStudentGroups,
            Short maxGroupSize
    ) {
    }
}
