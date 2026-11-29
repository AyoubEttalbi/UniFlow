package com.uniflow.backend.group.application;

import com.uniflow.backend.academic.application.AcademicCatalog;
import com.uniflow.backend.activity.application.ProjectCatalog;
import com.uniflow.backend.common.event.AnnouncementPublishedEvent;
import com.uniflow.backend.common.error.ApiException;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.group.domain.ActivityLog;
import com.uniflow.backend.group.domain.GroupMember;
import com.uniflow.backend.group.domain.ProjectGroup;
import com.uniflow.backend.group.domain.Task;
import com.uniflow.backend.group.domain.TaskStatus;
import com.uniflow.backend.group.infrastructure.ActivityLogRepository;
import com.uniflow.backend.group.infrastructure.GroupMemberRepository;
import com.uniflow.backend.group.infrastructure.ProjectGroupRepository;
import com.uniflow.backend.group.infrastructure.TaskRepository;
import com.uniflow.shared.dto.AnnouncementRequest;
import com.uniflow.shared.dto.ClassOverviewResponse;
import com.uniflow.shared.dto.GroupOverviewResponse;
import com.uniflow.shared.dto.InactiveStudentResponse;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class TeacherWorkspaceService {

    private static final int DEFAULT_INACTIVITY_DAYS = 7;

    private final ProjectGroupRepository groupRepository;
    private final TaskRepository taskRepository;
    private final GroupMemberRepository memberRepository;
    private final ActivityLogRepository logRepository;
    private final ProjectCatalog projectCatalog;
    private final AcademicCatalog academicCatalog;
    private final GroupAccessService accessService;
    private final ProgressCalculator progressCalculator;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public TeacherWorkspaceService(
            ProjectGroupRepository groupRepository,
            TaskRepository taskRepository,
            GroupMemberRepository memberRepository,
            ActivityLogRepository logRepository,
            ProjectCatalog projectCatalog,
            AcademicCatalog academicCatalog,
            GroupAccessService accessService,
            ProgressCalculator progressCalculator,
            ApplicationEventPublisher eventPublisher,
            Clock clock
    ) {
        this.groupRepository = groupRepository;
        this.taskRepository = taskRepository;
        this.memberRepository = memberRepository;
        this.logRepository = logRepository;
        this.projectCatalog = projectCatalog;
        this.academicCatalog = academicCatalog;
        this.accessService = accessService;
        this.progressCalculator = progressCalculator;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ClassOverviewResponse classOverview(SecurityPrincipal principal, UUID activityId, Integer inactivityDays) {
        ProjectCatalog.ProjectInfo project = accessService.requireProject(principal, activityId);
        accessService.requireManageProject(principal, project);

        List<ProjectGroup> groups = groupRepository.findAllByActivityIdOrderByCreatedAtAsc(activityId);
        if (groups.isEmpty()) {
            return new ClassOverviewResponse(activityId, List.of(), List.of(), List.of(), List.of());
        }
        List<UUID> groupIds = groups.stream().map(ProjectGroup::getId).toList();
        Map<UUID, List<Task>> tasksByGroup = taskRepository.findAllByGroupIdInOrderByCreatedAtAsc(groupIds)
                .stream().collect(Collectors.groupingBy(Task::getGroupId));
        Map<UUID, List<GroupMember>> membersByGroup = memberRepository.findAllByGroupIdInAndLeftAtIsNull(groupIds)
                .stream().collect(Collectors.groupingBy(GroupMember::getGroupId));

        Instant now = clock.instant();
        List<GroupOverviewResponse> overviews = groups.stream()
                .map(group -> toOverview(
                        group,
                        tasksByGroup.getOrDefault(group.getId(), List.of()),
                        membersByGroup.getOrDefault(group.getId(), List.of()),
                        project,
                        now))
                .toList();

        List<GroupOverviewResponse> atRisk = overviews.stream().filter(GroupOverviewResponse::atRisk).toList();
        List<GroupOverviewResponse> ranking = overviews.stream()
                .sorted(Comparator.comparing(GroupOverviewResponse::studentProgress).reversed())
                .toList();
        List<InactiveStudentResponse> inactive = inactiveStudents(groups, inactivityDays, now);
        return new ClassOverviewResponse(activityId, overviews, atRisk, ranking, inactive);
    }

    @Transactional(readOnly = true)
    public List<GroupOverviewResponse> atRisk(SecurityPrincipal principal, UUID activityId) {
        return classOverview(principal, activityId, DEFAULT_INACTIVITY_DAYS).atRisk();
    }

    @Transactional(readOnly = true)
    public List<GroupOverviewResponse> ranking(SecurityPrincipal principal, UUID activityId) {
        return classOverview(principal, activityId, DEFAULT_INACTIVITY_DAYS).ranking();
    }

    @Transactional(readOnly = true)
    public List<InactiveStudentResponse> inactiveStudents(SecurityPrincipal principal, UUID activityId, int days) {
        ProjectCatalog.ProjectInfo project = accessService.requireProject(principal, activityId);
        accessService.requireManageProject(principal, project);
        List<ProjectGroup> groups = groupRepository.findAllByActivityIdOrderByCreatedAtAsc(activityId);
        return inactiveStudents(groups, days, clock.instant());
    }

    @Transactional
    public void announce(SecurityPrincipal principal, UUID moduleId, AnnouncementRequest request) {
        var module = academicCatalog.findModule(principal.schoolId(), moduleId)
                .orElseThrow(() -> ApiException.notFound("MODULE_NOT_FOUND", "Module not found"));
        if (!principal.hasRole("ADMIN") && !module.teacherId().equals(principal.userId())) {
            throw ApiException.forbidden("ACCESS_DENIED", "You cannot announce in this module");
        }
        String title = request.title() == null ? "" : request.title().trim();
        String body = request.body() == null ? "" : request.body().trim();
        if (title.isBlank() || title.length() > 200) {
            throw ApiException.badRequest("INVALID_ANNOUNCEMENT", "Announcement title must be 1 to 200 characters");
        }
        if (body.isBlank()) {
            throw ApiException.badRequest("INVALID_ANNOUNCEMENT", "Announcement body is required");
        }
        Set<UUID> studentIds = academicCatalog.findActiveStudentIds(moduleId);
        if (!studentIds.isEmpty()) {
            eventPublisher.publishEvent(new AnnouncementPublishedEvent(
                    principal.schoolId(), moduleId, title, body,
                    studentIds.stream().toList(), clock.instant()));
        }
    }

    private GroupOverviewResponse toOverview(
            ProjectGroup group,
            List<Task> tasks,
            List<GroupMember> members,
            ProjectCatalog.ProjectInfo project,
            Instant now
    ) {
        ProgressCalculator.Summary summary = progressCalculator.calculate(tasks);
        int overdue = (int) tasks.stream()
                .filter(task -> task.getDueAt() != null && task.getDueAt().isBefore(now))
                .filter(task -> task.getStatus() != TaskStatus.APPROVED)
                .count();
        int blocked = (int) tasks.stream()
                .filter(task -> task.getStatus() != TaskStatus.APPROVED)
                .filter(task -> task.getBlockedByTaskId() != null)
                .count();
        long daysUntilDue = project.dueAt() == null
                ? 999
                : Duration.between(now, project.dueAt()).toDays();
        boolean nearTaskDeadline = tasks.stream()
                .filter(task -> task.getStatus() != TaskStatus.APPROVED)
                .anyMatch(task -> task.getDueAt() != null
                        && Duration.between(now, task.getDueAt()).toDays() <= 3);
        boolean atRisk = overdue > 0 || blocked > 0 || nearTaskDeadline
                || (daysUntilDue <= 3 && summary.studentProgress().compareTo(BigDecimal.ONE) < 0);
        return new GroupOverviewResponse(
                group.getId(),
                group.getName(),
                members.size(),
                summary.studentProgress(),
                summary.approvedProgress(),
                overdue,
                blocked,
                group.getLastActivityAt(),
                atRisk
        );
    }

    private List<InactiveStudentResponse> inactiveStudents(List<ProjectGroup> groups, int days, Instant now) {
        if (groups.isEmpty()) {
            return List.of();
        }
        List<UUID> groupIds = groups.stream().map(ProjectGroup::getId).toList();
        Instant since = now.minus(Duration.ofDays(days));
        Map<UUID, Instant> lastByStudent = logRepository.findAllByGroupIdInAndCreatedAtAfter(groupIds, since)
                .stream()
                .filter(log -> log.getActorId() != null)
                .collect(Collectors.toMap(
                        ActivityLog::getActorId,
                        ActivityLog::getCreatedAt,
                        (a, b) -> a.isAfter(b) ? a : b));

        Set<UUID> studentIds = memberRepository.findAllByGroupIdInAndLeftAtIsNull(groupIds).stream()
                .map(GroupMember::getStudentId)
                .collect(Collectors.toSet());
        List<InactiveStudentResponse> result = new ArrayList<>();
        for (UUID studentId : studentIds) {
            Instant last = lastByStudent.get(studentId);
            if (last == null) {
                result.add(new InactiveStudentResponse(studentId, null, 999));
            } else {
                long inactiveDays = Duration.between(last, now).toDays();
                if (inactiveDays >= days) {
                    result.add(new InactiveStudentResponse(studentId, last, inactiveDays));
                }
            }
        }
        return result;
    }
}
