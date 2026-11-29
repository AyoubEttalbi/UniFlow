package com.uniflow.backend.activity.application;

import com.uniflow.backend.academic.application.AcademicCatalog;
import com.uniflow.backend.activity.domain.Activity;
import com.uniflow.backend.activity.domain.ActivityStatus;
import com.uniflow.backend.activity.infrastructure.ActivityRepository;
import com.uniflow.backend.common.port.DeadlineSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class ActivityDeadlineSource implements DeadlineSource {

    private final ActivityRepository activityRepository;
    private final AcademicCatalog academicCatalog;

    public ActivityDeadlineSource(ActivityRepository activityRepository, AcademicCatalog academicCatalog) {
        this.activityRepository = activityRepository;
        this.academicCatalog = academicCatalog;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeadlineCandidate> findUpcoming(Instant now, Duration horizon) {
        Instant to = now.plus(horizon);
        return academicCatalog.findAllSchoolIds().stream()
                .flatMap(schoolId -> activityRepository
                        .findAllBySchoolIdAndStatusAndDueAtGreaterThanEqualAndDueAtLessThanOrderByDueAtAsc(
                                schoolId, ActivityStatus.PUBLISHED, now, to)
                        .stream())
                .map(this::toCandidate)
                .toList();
    }

    private DeadlineCandidate toCandidate(Activity activity) {
        String moduleCode = academicCatalog
                .findModules(activity.getSchoolId(), List.of(activity.getModuleId())).stream()
                .findFirst()
                .map(module -> module.code())
                .orElse("MODULE");
        return new DeadlineCandidate(
                activity.getId(),
                activity.getSchoolId(),
                activity.getModuleId(),
                moduleCode,
                activity.getType().name(),
                activity.getTitle(),
                activity.getDueAt(),
                List.copyOf(academicCatalog.findActiveStudentIds(activity.getModuleId()))
        );
    }
}
