package com.uniflow.backend.activity.application;

import com.uniflow.backend.academic.application.ModuleInfo;
import com.uniflow.backend.activity.domain.Activity;
import com.uniflow.backend.activity.domain.ActivityCompletion;
import com.uniflow.backend.activity.domain.ActivityStatus;
import com.uniflow.backend.activity.domain.CompletionStatus;
import com.uniflow.backend.activity.infrastructure.ActivityCompletionRepository;
import com.uniflow.backend.activity.infrastructure.ActivityRepository;
import com.uniflow.backend.common.error.ApiException;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.shared.dto.StudyPlanResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class StudySchedulerService {

    private final ActivityRepository activityRepository;
    private final ActivityCompletionRepository completionRepository;
    private final ActivityAccessService accessService;
    private final StudyScheduler scheduler;
    private final Clock clock;

    public StudySchedulerService(
            ActivityRepository activityRepository,
            ActivityCompletionRepository completionRepository,
            ActivityAccessService accessService,
            StudyScheduler scheduler,
            Clock clock
    ) {
        this.activityRepository = activityRepository;
        this.completionRepository = completionRepository;
        this.accessService = accessService;
        this.scheduler = scheduler;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public StudyPlanResponse plan(SecurityPrincipal principal, BigDecimal hoursPerDay,
                                  int days, UUID moduleId) {
        Instant now = clock.instant();
        ActivityAccessService.AccessScope scope = accessService.resolve(principal);
        List<UUID> moduleIds = scope.moduleIds().stream().toList();
        if (moduleId != null) {
            if (!scope.moduleIds().contains(moduleId)) {
                throw ApiException.notFound("MODULE_NOT_FOUND", "Module not found");
            }
            moduleIds = List.of(moduleId);
        }
        if (moduleIds.isEmpty()) {
            return scheduler.plan(List.of(), now, LocalDate.ofInstant(now, ZoneOffset.UTC), days, hoursPerDay);
        }
        Map<UUID, ModuleInfo> modules = scope.modules().stream()
                .collect(Collectors.toMap(ModuleInfo::id, Function.identity(), (first, second) -> first));
        List<Activity> activities = activityRepository
                .findAllByModuleIdInAndStatusOrderByDueAtAsc(moduleIds, ActivityStatus.PUBLISHED);
        Map<UUID, ActivityCompletion> completions = completionRepository
                .findAllByStudentIdAndActivityIdIn(principal.userId(),
                        activities.stream().map(Activity::getId).toList()).stream()
                .collect(Collectors.toMap(ActivityCompletion::getActivityId, Function.identity(),
                        (first, second) -> first));
        List<StudyScheduler.PlanInput> inputs = activities.stream()
                .map(activity -> toInput(activity, modules, completions, now))
                .toList();
        return scheduler.plan(inputs, now, LocalDate.ofInstant(now, ZoneOffset.UTC), days, hoursPerDay);
    }

    private StudyScheduler.PlanInput toInput(
            Activity activity,
            Map<UUID, ModuleInfo> modules,
            Map<UUID, ActivityCompletion> completions,
            Instant now
    ) {
        ActivityCompletion completion = completions.get(activity.getId());
        BigDecimal remaining = activity.getEstimatedHours();
        if (completion != null) {
            if (completion.getStatus() == CompletionStatus.COMPLETED) {
                remaining = BigDecimal.ZERO;
            } else if (completion.getRemainingHours() != null) {
                remaining = completion.getRemainingHours();
            }
        }
        String moduleCode = modules.get(activity.getModuleId()) == null
                ? "MODULE"
                : modules.get(activity.getModuleId()).code();
        int daysUntilDue = activity.getDueAt() == null
                ? 30
                : Math.max(0, (int) Math.ceil(Duration.between(now, activity.getDueAt()).getSeconds() / 86400.0));
        return new StudyScheduler.PlanInput(
                activity.getId(),
                moduleCode,
                activity.getTitle(),
                activity.getDueAt(),
                remaining,
                activity.getWeight(),
                activity.getManualPriority() == null ? null : activity.getManualPriority().intValue(),
                daysUntilDue
        );
    }
}
