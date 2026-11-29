package com.uniflow.backend.group.application;

import com.uniflow.backend.activity.application.ProjectCatalog;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.group.domain.ActivityLog;
import com.uniflow.backend.group.domain.ContributionCalculator;
import com.uniflow.backend.group.domain.GroupHealthAnalyzer;
import com.uniflow.backend.group.domain.GroupMember;
import com.uniflow.backend.group.domain.ProjectGroup;
import com.uniflow.backend.group.domain.RiskPredictor;
import com.uniflow.backend.group.domain.SubmissionStatus;
import com.uniflow.backend.group.domain.Task;
import com.uniflow.backend.group.domain.TaskAnalysisInput;
import com.uniflow.backend.group.domain.TaskStatus;
import com.uniflow.backend.group.domain.TaskSubmission;
import com.uniflow.backend.group.infrastructure.ActivityLogRepository;
import com.uniflow.backend.group.infrastructure.GroupMemberRepository;
import com.uniflow.backend.group.infrastructure.ProjectGroupRepository;
import com.uniflow.backend.group.infrastructure.TaskRepository;
import com.uniflow.backend.group.infrastructure.TaskSubmissionRepository;
import com.uniflow.shared.dto.ContributionResponse;
import com.uniflow.shared.dto.ContributionWeightsResponse;
import com.uniflow.shared.dto.GroupHealthResponse;
import com.uniflow.shared.dto.GroupIntelligenceResponse;
import com.uniflow.shared.dto.GroupRiskResponse;
import com.uniflow.shared.dto.HeatmapCellResponse;
import com.uniflow.shared.dto.HeatmapResponse;
import com.uniflow.shared.dto.HeatmapRowResponse;
import com.uniflow.shared.dto.HealthFlagResponse;
import com.uniflow.shared.dto.MemberContributionResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class GroupIntelligenceService {

    private static final int INACTIVITY_DAYS = 7;
    private static final int ACTIVITY_LOOKBACK_DAYS = 30;

    private final ProjectGroupRepository groupRepository;
    private final TaskRepository taskRepository;
    private final GroupMemberRepository memberRepository;
    private final TaskSubmissionRepository submissionRepository;
    private final ActivityLogRepository logRepository;
    private final GroupAccessService accessService;
    private final ProgressCalculator progressCalculator;
    private final EvaluationPort evaluationPort;
    private final ContributionProperties contributionProperties;
    private final Clock clock;

    public GroupIntelligenceService(
            ProjectGroupRepository groupRepository,
            TaskRepository taskRepository,
            GroupMemberRepository memberRepository,
            TaskSubmissionRepository submissionRepository,
            ActivityLogRepository logRepository,
            GroupAccessService accessService,
            ProgressCalculator progressCalculator,
            EvaluationPort evaluationPort,
            ContributionProperties contributionProperties,
            Clock clock
    ) {
        this.groupRepository = groupRepository;
        this.taskRepository = taskRepository;
        this.memberRepository = memberRepository;
        this.submissionRepository = submissionRepository;
        this.logRepository = logRepository;
        this.accessService = accessService;
        this.progressCalculator = progressCalculator;
        this.evaluationPort = evaluationPort;
        this.contributionProperties = contributionProperties;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public GroupIntelligenceResponse intelligence(SecurityPrincipal principal, UUID groupId) {
        Context context = context(principal, groupId);
        return new GroupIntelligenceResponse(contribution(context), health(context), risk(context));
    }

    @Transactional(readOnly = true)
    public ContributionResponse contribution(SecurityPrincipal principal, UUID groupId) {
        return contribution(context(principal, groupId));
    }

    @Transactional(readOnly = true)
    public GroupHealthResponse health(SecurityPrincipal principal, UUID groupId) {
        return health(context(principal, groupId));
    }

    @Transactional(readOnly = true)
    public GroupRiskResponse risk(SecurityPrincipal principal, UUID groupId) {
        return risk(context(principal, groupId));
    }

    @Transactional(readOnly = true)
    public HeatmapResponse heatmap(SecurityPrincipal principal, UUID activityId) {
        ProjectCatalog.ProjectInfo project = accessService.requireProject(principal, activityId);
        accessService.requireManageProject(principal, project);
        List<ProjectGroup> groups = groupRepository.findAllByActivityIdOrderByCreatedAtAsc(activityId);
        if (groups.isEmpty()) {
            return new HeatmapResponse(activityId, List.of(), List.of());
        }

        List<UUID> groupIds = groups.stream().map(ProjectGroup::getId).toList();
        Map<UUID, List<Task>> tasksByGroup = taskRepository.findAllByGroupIdInOrderByCreatedAtAsc(groupIds)
                .stream().collect(Collectors.groupingBy(Task::getGroupId));
        Map<UUID, List<GroupMember>> membersByGroup = memberRepository
                .findAllByGroupIdInAndLeftAtIsNull(groupIds)
                .stream().collect(Collectors.groupingBy(GroupMember::getGroupId));
        Map<UUID, List<ActivityLog>> logsByGroup = recentLogs(groupIds)
                .stream().collect(Collectors.groupingBy(ActivityLog::getGroupId));

        LinkedHashSet<String> milestones = new LinkedHashSet<>();
        for (ProjectGroup group : groups) {
            tasksByGroup.getOrDefault(group.getId(), List.of()).stream()
                    .filter(Task::isMilestone)
                    .map(Task::getTitle)
                    .forEach(milestones::add);
        }
        List<String> milestoneTitles = List.copyOf(milestones);
        Instant now = clock.instant();
        List<HeatmapRowResponse> rows = new ArrayList<>();
        for (ProjectGroup group : groups) {
            List<Task> tasks = tasksByGroup.getOrDefault(group.getId(), List.of());
            List<GroupMember> members = membersByGroup.getOrDefault(group.getId(), List.of());
            List<ActivityLog> logs = logsByGroup.getOrDefault(group.getId(), List.of());
            Map<UUID, String> labels = labels(members);
            List<TaskAnalysisInput> inputs = tasks.stream().map(TaskAnalysisInput::from).toList();
            GroupHealthAnalyzer.Result healthResult = new GroupHealthAnalyzer().analyze(
                    group.getId(),
                    inputs,
                    members.stream().map(GroupMember::getId).toList(),
                    labels,
                    lastActivityByMember(members, logs),
                    progressCalculator.calculate(tasks).studentProgress(),
                    now,
                    project.dueAt(),
                    INACTIVITY_DAYS);
            RiskPredictor.Result riskResult = new RiskPredictor().predict(
                    group.getId(),
                    inputs,
                    now,
                    project.dueAt(),
                    group.getCreatedAt(),
                    lastGroupActivity(logs, group.getLastActivityAt()));
            List<HeatmapCellResponse> cells = milestoneTitles.stream()
                    .map(title -> toCell(title, tasks))
                    .toList();
            rows.add(new HeatmapRowResponse(
                    group.getId(), group.getName(), healthResult.severity(), riskResult.status(), cells));
        }
        return new HeatmapResponse(activityId, milestoneTitles, rows);
    }

    private Context context(SecurityPrincipal principal, UUID groupId) {
        ProjectGroup group = accessService.requireGroup(groupId);
        ProjectCatalog.ProjectInfo project = accessService.requireViewGroup(principal, group);
        List<Task> tasks = taskRepository.findAllByGroupIdOrderByCreatedAtAsc(groupId);
        List<GroupMember> members = memberRepository.findAllByGroupIdAndLeftAtIsNullOrderByJoinedAtAsc(groupId);
        List<ActivityLog> logs = recentLogs(List.of(groupId));
        return new Context(
                group,
                project,
                tasks,
                members,
                labels(members),
                lastActivityByMember(members, logs),
                lastGroupActivity(logs, group.getLastActivityAt()),
                clock.instant());
    }

    private List<ActivityLog> recentLogs(Collection<UUID> groupIds) {
        if (groupIds.isEmpty()) {
            return List.of();
        }
        return logRepository.findAllByGroupIdInAndCreatedAtAfter(groupIds,
                clock.instant().minus(Duration.ofDays(ACTIVITY_LOOKBACK_DAYS)));
    }

    private Map<UUID, Instant> lastActivityByMember(List<GroupMember> members, List<ActivityLog> logs) {
        Map<UUID, UUID> memberIdByStudent = members.stream()
                .collect(Collectors.toMap(GroupMember::getStudentId, GroupMember::getId, (a, b) -> a));
        Map<UUID, Instant> result = new LinkedHashMap<>();
        for (ActivityLog log : logs) {
            UUID memberId = log.getActorId() == null ? null : memberIdByStudent.get(log.getActorId());
            if (memberId == null) {
                continue;
            }
            result.merge(memberId, log.getCreatedAt(), (a, b) -> a.isAfter(b) ? a : b);
        }
        return result;
    }

    private Instant lastGroupActivity(List<ActivityLog> logs, Instant fallback) {
        return logs.stream()
                .map(ActivityLog::getCreatedAt)
                .filter(java.util.Objects::nonNull)
                .max(Instant::compareTo)
                .orElse(fallback);
    }

    private ContributionResponse contribution(Context context) {
        List<Task> tasks = context.tasks();
        List<GroupMember> members = context.members();
        Map<UUID, UUID> memberIdByStudent = members.stream()
                .collect(Collectors.toMap(GroupMember::getStudentId, GroupMember::getId, (a, b) -> a));
        Map<UUID, UUID> assigneeByTask = tasks.stream()
                .filter(task -> task.getAssigneeMemberId() != null)
                .collect(Collectors.toMap(Task::getId, Task::getAssigneeMemberId));

        List<TaskSubmission> submissions = submissionRepository
                .findAllByTaskIdIn(tasks.stream().map(Task::getId).toList());
        Map<UUID, Long> deliverablesByMember = new HashMap<>();
        Map<UUID, BigDecimal> effortByMember = new HashMap<>();
        Map<UUID, UUID> submissionToMember = new LinkedHashMap<>();
        for (Task task : tasks) {
            if (task.getStatus() == TaskStatus.APPROVED && task.getAssigneeMemberId() != null) {
                effortByMember.merge(task.getAssigneeMemberId(), safe(task.getEstimatedHours()), BigDecimal::add);
            }
        }
        for (TaskSubmission submission : submissions) {
            UUID memberId = assigneeByTask.get(submission.getTaskId());
            if (memberId == null) {
                memberId = memberIdByStudent.get(submission.getSubmittedBy());
            }
            if (memberId != null) {
                submissionToMember.put(submission.getId(), memberId);
                if (submission.getStatus() == SubmissionStatus.APPROVED) {
                    deliverablesByMember.merge(memberId, 1L, Long::sum);
                }
            }
        }

        List<ContributionCalculator.MemberInput> inputs = members.stream()
                .map(member -> new ContributionCalculator.MemberInput(
                        member.getId(),
                        context.labels().get(member.getId()),
                        effortByMember.getOrDefault(member.getId(), BigDecimal.ZERO),
                        deliverablesByMember.getOrDefault(member.getId(), 0L)))
                .toList();
        List<ContributionCalculator.EvaluationInput> evaluations = evaluationPort
                .teacherScores(context.group().getId(), submissionToMember).stream()
                .map(score -> new ContributionCalculator.EvaluationInput(
                        score.memberId(), score.score(), score.maxScore()))
                .toList();
        List<ContributionCalculator.PeerInput> peers = evaluationPort
                .peerScores(context.group().getId()).stream()
                .map(score -> new ContributionCalculator.PeerInput(
                        score.reviewerMemberId(), score.revieweeMemberId(), score.score()))
                .toList();
        ContributionCalculator.Result result = new ContributionCalculator(contributionProperties.toWeights())
                .calculate(inputs, peers, evaluations);
        var weights = contributionProperties.toWeights();
        return new ContributionResponse(
                context.group().getId(),
                result.totalContribution(),
                new ContributionWeightsResponse(weights.acceptedEffort(), weights.deliverables(),
                        weights.peerReview(), weights.teacherEvaluation()),
                result.activeComponents(),
                result.members().stream().map(this::toMemberResponse).toList());
    }

    private GroupHealthResponse health(Context context) {
        List<TaskAnalysisInput> tasks = context.tasks().stream().map(TaskAnalysisInput::from).toList();
        GroupHealthAnalyzer.Result result = new GroupHealthAnalyzer().analyze(
                context.group().getId(),
                tasks,
                context.members().stream().map(GroupMember::getId).toList(),
                context.labels(),
                context.lastActivity(),
                progressCalculator.calculate(context.tasks()).studentProgress(),
                context.now(),
                context.project().dueAt(),
                INACTIVITY_DAYS);
        return new GroupHealthResponse(
                result.groupId(),
                result.severity(),
                result.flags().stream()
                        .map(flag -> new HealthFlagResponse(flag.code(), flag.message(), flag.detail()))
                        .toList(),
                result.explanation());
    }

    private GroupRiskResponse risk(Context context) {
        RiskPredictor.Result result = new RiskPredictor().predict(
                context.group().getId(),
                context.tasks().stream().map(TaskAnalysisInput::from).toList(),
                context.now(),
                context.project().dueAt(),
                context.group().getCreatedAt(),
                context.lastGroupActivity());
        return new GroupRiskResponse(
                result.groupId(),
                result.status(),
                result.velocityHoursPerDay(),
                result.remainingEffortHours(),
                result.projectedFinish(),
                result.deadline(),
                result.daysLate(),
                result.explanation());
    }

    private HeatmapCellResponse toCell(String title, List<Task> tasks) {
        Task task = tasks.stream()
                .filter(candidate -> candidate.isMilestone() && title.equals(candidate.getTitle()))
                .findFirst()
                .orElse(null);
        if (task == null) {
            return new HeatmapCellResponse(title, "MISSING", BigDecimal.ZERO, false);
        }
        BigDecimal progress = BigDecimal.valueOf(task.getProgressPercent())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        return new HeatmapCellResponse(title, task.getStatus().name(), progress,
                task.getBlockedByTaskId() != null);
    }

    private MemberContributionResponse toMemberResponse(ContributionCalculator.MemberResult member) {
        return new MemberContributionResponse(
                member.label(),
                member.contribution(),
                member.acceptedEffortShare(),
                member.deliverablesShare(),
                member.peerReviewShare(),
                member.teacherEvaluationShare(),
                member.approvedEffortHours(),
                member.approvedDeliverables());
    }

    private Map<UUID, String> labels(List<GroupMember> members) {
        List<GroupMember> ordered = new ArrayList<>(members);
        ordered.sort(Comparator.comparing(GroupMember::getJoinedAt)
                .thenComparing(member -> member.getId().toString()));
        Map<UUID, String> labels = new LinkedHashMap<>();
        for (int i = 0; i < ordered.size(); i++) {
            labels.put(ordered.get(i).getId(), "Member " + (char) ('A' + i));
        }
        return labels;
    }

    private BigDecimal safe(BigDecimal source) {
        return source == null || source.signum() < 0 ? BigDecimal.ZERO : source;
    }

    private record Context(
            ProjectGroup group,
            ProjectCatalog.ProjectInfo project,
            List<Task> tasks,
            List<GroupMember> members,
            Map<UUID, String> labels,
            Map<UUID, Instant> lastActivity,
            Instant lastGroupActivity,
            Instant now
    ) {
    }
}
