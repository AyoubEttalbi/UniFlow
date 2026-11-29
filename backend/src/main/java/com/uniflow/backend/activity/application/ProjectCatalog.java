package com.uniflow.backend.activity.application;

import java.util.Optional;
import java.util.UUID;

public interface ProjectCatalog {

    Optional<ProjectInfo> findProject(UUID schoolId, UUID activityId);

    record ProjectInfo(
            UUID id,
            UUID schoolId,
            UUID moduleId,
            String status,
            boolean allowStudentGroups,
            Short maxGroupSize
    ) {
    }
}
