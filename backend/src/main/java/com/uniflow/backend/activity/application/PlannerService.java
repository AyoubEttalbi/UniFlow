package com.uniflow.backend.activity.application;

import com.uniflow.backend.academic.application.AcademicCatalog;
import com.uniflow.backend.academic.application.ModuleInfo;
import com.uniflow.backend.activity.domain.Activity;
import com.uniflow.backend.activity.domain.ActivityCompletion;
import com.uniflow.backend.activity.domain.ActivityStatus;
import com.uniflow.backend.activity.domain.ActivityType;
import com.uniflow.backend.activity.domain.CompletionStatus;
import com.uniflow.backend.activity.infrastructure.ActivityCompletionRepository;
import com.uniflow.backend.activity.infrastructure.ActivityRepository;
import com.uniflow.backend.common.error.ApiException;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.shared.dto.ActivityResponse;
import com.uniflow.shared.dto.CalendarEvent;
import com.uniflow.shared.dto.PageResponse;
import com.uniflow.shared.dto.PlannerDashboardResponse;
import com.uniflow.shared.dto.PlannerModule;
import com.uniflow.shared.dto.WorkloadItem;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PlannerService {

    private final ActivityRepository activityRepository;
    private final ActivityCompletionRepository completionRepository;
    private final AcademicCatalog academicCatalog;
    private final ActivityAccessService accessService;
    private final ActivityMapper activityMapper;
    private final WorkloadCalculator workloadCalculator;
    private final IcsExporter icsExporter;
    private final Clock clock;

    public PlannerService(
            ActivityRepository activityRepository,
            ActivityCompletionRepository completionRepository,
            AcademicCatalog academicCatalog,
            ActivityAccessService accessService,
            ActivityMapper activityMapper,
            WorkloadCalculator workloadCalculator,
            IcsExporter icsExporter,
            Clock clock
    ) {
        this.activityRepository = activityRepository;
        this.completionRepository = completionRepository;
        this.academicCatalog = academicCatalog;
        this.accessService = accessService;
        this.activityMapper = activityMapper;
        this.workloadCalculator = workloadCalculator;
        this.icsExporter = icsExporter;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<ActivityResponse> search(
            SecurityPrincipal principal,
            UUID moduleId,
            String type,
            String status,
            Instant from,
            Instant to,
            String query,
            int page,
            int size
    ) {
        ActivityAccessService.AccessScope scope = accessService.resolve(principal);
        if (moduleId != null && !scope.moduleIds().contains(moduleId)) {
            throw ApiException.forbidden("ACCESS_DENIED", "You cannot access this module");
        }
        if (from != null && to != null && !from.isBefore(to)) {
            throw ApiException.badRequest("INVALID_DATE_RANGE", "The start of the range must be before the end");
        }

        ActivityType typeFilter = parseType(type);
        ActivityStatus statusFilter = parseStatus(status);
        if (scope.student() && statusFilter != null && statusFilter != ActivityStatus.PUBLISHED) {
            throw ApiException.forbidden("ACCESS_DENIED", "Students can only view published activities");
        }

        String normalizedQuery = query == null || query.isBlank() ? null : query.trim();
        Specification<Activity> specification = buildSpecification(
                principal,
                scope,
                moduleId,
                typeFilter,
                statusFilter,
                from,
                to,
                normalizedQuery
        );

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        PageRequest pageRequest = PageRequest.of(
                safePage,
                safeSize,
                Sort.by(Sort.Order.asc("dueAt"), Sort.Order.desc("createdAt"), Sort.Order.desc("id"))
        );
        Page<Activity> result = activityRepository.findAll(specification, pageRequest);

        Map<UUID, ModuleInfo> modules = moduleMap(principal.schoolId(), result.getContent());
        Map<UUID, ActivityCompletion> completions = completionMap(principal, result.getContent());

        List<ActivityResponse> content = result.getContent().stream()
                .map(activity -> activityMapper.toResponse(
                        activity,
                        modules.get(activity.getModuleId()),
                        completions.get(activity.getId()),
                        List.of()
                ))
                .toList();

        return new PageResponse<>(
                content,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    @Transactional(readOnly = true)
    public PlannerDashboardResponse dashboard(SecurityPrincipal principal) {
        Instant now = clock.instant();
        ActivityAccessService.AccessScope scope = accessService.resolve(principal);
        List<Activity> activities = loadPublished(principal.schoolId(), scope);
        Map<UUID, ModuleInfo> modules = moduleMap(principal.schoolId(), activities);
        Map<UUID, ActivityCompletion> completions = completionMap(principal, activities);

        List<WorkloadCalculator.WorkloadInput> inputs = buildInputs(activities, modules, completions);
        WorkloadCalculator.WorkloadSummary summary = workloadCalculator.calculate(inputs, now);
        List<WorkloadItem> items = summary.items().stream()
                .map(this::toWorkloadItem)
                .toList();

        List<WorkloadItem> todayPlan = items.stream()
                .filter(item -> item.suggestedHoursToday() != null && item.suggestedHoursToday().signum() > 0)
                .toList();
        List<WorkloadItem> upcoming = items.stream()
                .filter(item -> item.dueAt() != null && !item.dueAt().isBefore(now))
                .sorted(Comparator.comparing(WorkloadItem::dueAt))
                .limit(10)
                .toList();
        List<WorkloadItem> overdue = items.stream()
                .filter(item -> item.dueAt() != null && item.dueAt().isBefore(now))
                .sorted(Comparator.comparing(WorkloadItem::dueAt))
                .limit(10)
                .toList();

        return new PlannerDashboardResponse(
                role(principal),
                now,
                summary.totalRemainingHours(),
                summary.recommendedDailyHours(),
                summary.highWorkload(),
                summary.farthestDeadlineDays(),
                todayPlan,
                upcoming,
                overdue,
                scope.modules().stream()
                        .map(module -> new PlannerModule(module.id(), module.code(), module.name()))
                        .toList()
        );
    }

    @Transactional(readOnly = true)
    public List<PlannerModule> myModules(SecurityPrincipal principal) {
        return accessService.resolve(principal).modules().stream()
                .map(module -> new PlannerModule(module.id(), module.code(), module.name()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CalendarEvent> calendar(
            SecurityPrincipal principal,
            Instant from,
            Instant to,
            UUID moduleId
    ) {
        Instant now = clock.instant();
        Instant rangeStart = from == null ? now.minus(Duration.ofDays(30)) : from;
        Instant rangeEnd = to == null ? now.plus(Duration.ofDays(90)) : to;
        if (!rangeStart.isBefore(rangeEnd)) {
            throw ApiException.badRequest("INVALID_DATE_RANGE", "The start of the range must be before the end");
        }
        if (Duration.between(rangeStart, rangeEnd).toDays() > 400) {
            throw ApiException.badRequest("INVALID_DATE_RANGE", "Calendar ranges are limited to 400 days");
        }

        ActivityAccessService.AccessScope scope = accessService.resolve(principal);
        if (moduleId != null && !scope.moduleIds().contains(moduleId)) {
            throw ApiException.forbidden("ACCESS_DENIED", "You cannot access this module");
        }

        List<Activity> activities;
        if (scope.restricted()) {
            if (scope.moduleIds().isEmpty()) {
                activities = List.of();
            } else {
                activities = activityRepository
                        .findAllByModuleIdInAndStatusAndDueAtGreaterThanEqualAndDueAtLessThanOrderByDueAtAsc(
                                scope.moduleIds(),
                                ActivityStatus.PUBLISHED,
                                rangeStart,
                                rangeEnd
                        );
            }
        } else {
            activities = activityRepository
                    .findAllBySchoolIdAndStatusAndDueAtGreaterThanEqualAndDueAtLessThanOrderByDueAtAsc(
                            principal.schoolId(),
                            ActivityStatus.PUBLISHED,
                            rangeStart,
                            rangeEnd
                    );
        }
        if (moduleId != null) {
            activities = activities.stream()
                    .filter(activity -> activity.getModuleId().equals(moduleId))
                    .toList();
        }

        Map<UUID, ModuleInfo> modules = moduleMap(principal.schoolId(), activities);
        Map<UUID, ActivityCompletion> completions = completionMap(principal, activities);
        return activities.stream()
                .map(activity -> activityMapper.toCalendarEvent(
                        activity,
                        modules.get(activity.getModuleId()),
                        completions.get(activity.getId())
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public String exportIcs(SecurityPrincipal principal, Instant from, Instant to, UUID moduleId) {
        return icsExporter.export(calendar(principal, from, to, moduleId), clock.instant());
    }

    private Specification<Activity> buildSpecification(
            SecurityPrincipal principal,
            ActivityAccessService.AccessScope scope,
            UUID moduleId,
            ActivityType type,
            ActivityStatus status,
            Instant from,
            Instant to,
            String query
    ) {
        return (root, criteriaQuery, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(builder.equal(root.get("schoolId"), principal.schoolId()));

            if (scope.restricted()) {
                if (scope.moduleIds().isEmpty()) {
                    predicates.add(builder.disjunction());
                } else {
                    predicates.add(root.get("moduleId").in(scope.moduleIds()));
                }
            }
            if (moduleId != null) {
                predicates.add(builder.equal(root.get("moduleId"), moduleId));
            }
            if (scope.student()) {
                predicates.add(builder.equal(root.get("status"), ActivityStatus.PUBLISHED));
            } else if (status != null) {
                predicates.add(builder.equal(root.get("status"), status));
            }
            if (type != null) {
                predicates.add(builder.equal(root.get("type"), type));
            }
            if (from != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("dueAt"), from));
            }
            if (to != null) {
                predicates.add(builder.lessThan(root.get("dueAt"), to));
            }
            if (query != null) {
                String like = "%" + query.toLowerCase(Locale.ROOT) + "%";
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("title")), like),
                        builder.like(builder.lower(root.get("description")), like)
                ));
            }
            return builder.and(predicates.toArray(new Predicate[0]));
        };
    }

    private List<Activity> loadPublished(UUID schoolId, ActivityAccessService.AccessScope scope) {
        if (scope.restricted()) {
            if (scope.moduleIds().isEmpty()) {
                return List.of();
            }
            return activityRepository.findTop500ByModuleIdInAndStatusOrderByDueAtAsc(
                    scope.moduleIds(),
                    ActivityStatus.PUBLISHED
            );
        }
        return activityRepository.findTop500BySchoolIdAndStatusOrderByDueAtAsc(
                schoolId,
                ActivityStatus.PUBLISHED
        );
    }

    private Map<UUID, ModuleInfo> moduleMap(UUID schoolId, List<Activity> activities) {
        Set<UUID> moduleIds = activities.stream()
                .map(Activity::getModuleId)
                .collect(Collectors.toSet());
        return academicCatalog.findModules(schoolId, moduleIds).stream()
                .collect(Collectors.toMap(ModuleInfo::id, Function.identity()));
    }

    private Map<UUID, ActivityCompletion> completionMap(SecurityPrincipal principal, List<Activity> activities) {
        if (!principal.hasRole("STUDENT") || activities.isEmpty()) {
            return Map.of();
        }
        List<UUID> activityIds = activities.stream().map(Activity::getId).toList();
        return completionRepository.findAllByStudentIdAndActivityIdIn(principal.userId(), activityIds).stream()
                .collect(Collectors.toMap(ActivityCompletion::getActivityId, Function.identity()));
    }

    private List<WorkloadCalculator.WorkloadInput> buildInputs(
            List<Activity> activities,
            Map<UUID, ModuleInfo> modules,
            Map<UUID, ActivityCompletion> completions
    ) {
        List<WorkloadCalculator.WorkloadInput> inputs = new ArrayList<>();
        for (Activity activity : activities) {
            ModuleInfo module = modules.get(activity.getModuleId());
            if (module == null) {
                continue;
            }
            ActivityCompletion completion = activity.getType() == ActivityType.PROJECT
                    ? null
                    : completions.get(activity.getId());

            BigDecimal remaining = activity.getEstimatedHours();
            String completionStatus = null;
            if (completion != null) {
                completionStatus = completion.getStatus().name();
                if (completion.getStatus() == CompletionStatus.COMPLETED) {
                    remaining = BigDecimal.ZERO;
                } else if (completion.getRemainingHours() != null) {
                    remaining = completion.getRemainingHours();
                }
            }

            inputs.add(new WorkloadCalculator.WorkloadInput(
                    activity.getId(),
                    activity.getTitle(),
                    activity.getModuleId(),
                    module.code(),
                    module.name(),
                    activity.getType().name(),
                    activity.getDueAt(),
                    activity.getEstimatedHours(),
                    activity.getWeight(),
                    activity.getManualPriority() == null ? null : activity.getManualPriority().intValue(),
                    completionStatus,
                    remaining
            ));
        }
        return inputs;
    }

    private WorkloadItem toWorkloadItem(WorkloadCalculator.CalculatedItem item) {
        WorkloadCalculator.WorkloadInput input = item.input();
        return new WorkloadItem(
                input.activityId(),
                input.title(),
                input.moduleId(),
                input.moduleCode(),
                input.moduleName(),
                input.type(),
                input.dueAt(),
                input.estimatedHours(),
                input.remainingHours(),
                item.daysUntilDue(),
                item.priorityScore(),
                input.manualPriority(),
                item.suggestedHoursToday()
        );
    }

    private ActivityType parseType(String type) {
        if (type == null || type.isBlank()) {
            return null;
        }
        try {
            return ActivityType.valueOf(type.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw ApiException.badRequest("INVALID_ACTIVITY_TYPE", "Unknown activity type");
        }
    }

    private ActivityStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return ActivityStatus.valueOf(status.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw ApiException.badRequest("INVALID_ACTIVITY_STATUS", "Unknown activity status");
        }
    }

    private String role(SecurityPrincipal principal) {
        if (principal.hasRole("ADMIN")) {
            return "ADMIN";
        }
        if (principal.hasRole("TEACHER")) {
            return "TEACHER";
        }
        return "STUDENT";
    }
}
