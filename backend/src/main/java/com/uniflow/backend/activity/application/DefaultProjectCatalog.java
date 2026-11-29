package com.uniflow.backend.activity.application;

import com.uniflow.backend.activity.domain.Activity;
import com.uniflow.backend.activity.domain.ActivityType;
import com.uniflow.backend.activity.infrastructure.ActivityRepository;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class DefaultProjectCatalog implements ProjectCatalog {

    private final ActivityRepository activityRepository;

    public DefaultProjectCatalog(ActivityRepository activityRepository) {
        this.activityRepository = activityRepository;
    }

    @Override
    public Optional<ProjectInfo> findProject(UUID schoolId, UUID activityId) {
        return activityRepository.findById(activityId)
                .filter(activity -> activity.getType() == ActivityType.PROJECT)
                .filter(activity -> activity.getSchoolId().equals(schoolId))
                .map(this::toInfo);
    }

    @Override
    public List<ProjectInfo> findProjects(UUID schoolId, Collection<UUID> activityIds) {
        return activityRepository.findAllById(activityIds).stream()
                .filter(activity -> activity.getType() == ActivityType.PROJECT)
                .filter(activity -> activity.getSchoolId().equals(schoolId))
                .map(this::toInfo)
                .toList();
    }

    private ProjectInfo toInfo(Activity activity) {
        return new ProjectInfo(
                activity.getId(),
                activity.getSchoolId(),
                activity.getModuleId(),
                activity.getStatus().name(),
                activity.getDueAt(),
                activity.isAllowStudentGroups(),
                activity.getMaxGroupSize()
        );
    }
}
