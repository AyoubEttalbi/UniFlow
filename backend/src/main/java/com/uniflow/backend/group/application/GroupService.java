package com.uniflow.backend.group.application;

import com.uniflow.backend.academic.application.AcademicCatalog;
import com.uniflow.backend.activity.application.ProjectCatalog;
import com.uniflow.backend.common.error.ApiException;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.group.domain.ActivityLog;
import com.uniflow.backend.group.domain.GroupMember;
import com.uniflow.backend.group.domain.GroupRole;
import com.uniflow.backend.group.domain.GroupStatus;
import com.uniflow.backend.group.domain.InviteRedemption;
import com.uniflow.backend.group.domain.ProjectGroup;
import com.uniflow.backend.group.domain.Task;
import com.uniflow.backend.group.domain.TaskStatus;
import com.uniflow.backend.group.infrastructure.ActivityLogRepository;
import com.uniflow.backend.group.infrastructure.GroupMemberRepository;
import com.uniflow.backend.group.infrastructure.InviteRedemptionRepository;
import com.uniflow.backend.group.infrastructure.ProjectGroupRepository;
import com.uniflow.backend.group.infrastructure.TaskRepository;
import com.uniflow.shared.dto.GroupMemberResponse;
import com.uniflow.shared.dto.GroupProgressResponse;
import com.uniflow.shared.dto.GroupRequest;
import com.uniflow.shared.dto.GroupResponse;
import com.uniflow.shared.dto.JoinGroupRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class GroupService {

    private static final char[] INVITE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ProjectGroupRepository groupRepository;
    private final GroupMemberRepository memberRepository;
    private final InviteRedemptionRepository redemptionRepository;
    private final TaskRepository taskRepository;
    private final ActivityLogRepository logRepository;
    private final ProjectCatalog projectCatalog;
    private final AcademicCatalog academicCatalog;
    private final GroupAccessService accessService;
    private final ProgressCalculator progressCalculator;
    private final Clock clock;

    public GroupService(
            ProjectGroupRepository groupRepository,
            GroupMemberRepository memberRepository,
            InviteRedemptionRepository redemptionRepository,
            TaskRepository taskRepository,
            ActivityLogRepository logRepository,
            ProjectCatalog projectCatalog,
            AcademicCatalog academicCatalog,
            GroupAccessService accessService,
            ProgressCalculator progressCalculator,
            Clock clock
    ) {
        this.groupRepository = groupRepository;
        this.memberRepository = memberRepository;
        this.redemptionRepository = redemptionRepository;
        this.taskRepository = taskRepository;
        this.logRepository = logRepository;
        this.projectCatalog = projectCatalog;
        this.academicCatalog = academicCatalog;
        this.accessService = accessService;
        this.progressCalculator = progressCalculator;
        this.clock = clock;
    }

    @Transactional
    public GroupResponse createGroup(SecurityPrincipal principal, UUID activityId, GroupRequest request) {
        ProjectCatalog.ProjectInfo project = accessService.requireProject(principal, activityId);
        boolean manager = accessService.canManageProject(principal, project);
        if (!manager) {
            if (!project.allowStudentGroups()) {
                throw ApiException.forbidden("GROUP_CREATION_DISABLED", "Students cannot create groups for this project");
            }
            if (memberRepository.existsByActivityIdAndStudentIdAndLeftAtIsNull(activityId, principal.userId())) {
                throw ApiException.conflict("ALREADY_IN_GROUP", "You already belong to a group for this project");
            }
        }
        String name = request.name() == null ? "" : request.name().trim();
        if (name.isBlank() || name.length() > 120) {
            throw ApiException.badRequest("INVALID_GROUP_NAME", "Group name must be 1 to 120 characters");
        }
        if (groupRepository.existsByActivityIdAndNameIgnoreCase(activityId, name)) {
            throw ApiException.conflict("GROUP_NAME_TAKEN", "A group with this name already exists");
        }
        Instant now = clock.instant();
        ProjectGroup group = new ProjectGroup(
                principal.schoolId(),
                activityId,
                name,
                generateInviteCode(),
                request.inviteCodeExpiresAt(),
                principal.userId()
        );
        group.touch(now);
        group = groupRepository.saveAndFlush(group);

        if (!manager) {
            memberRepository.saveAndFlush(new GroupMember(
                    group.getId(), activityId, principal.userId(), GroupRole.LEADER, now));
        }
        log(principal, group, "GROUP_CREATED", "PROJECT_GROUP", group.getId());
        return toResponse(group, project.moduleId());
    }

    @Transactional
    public GroupResponse joinGroup(SecurityPrincipal principal, UUID groupId, JoinGroupRequest request) {
        if (!principal.hasRole("STUDENT")) {
            throw ApiException.forbidden("ACCESS_DENIED", "Only students can join groups by invite code");
        }
        ProjectGroup group = accessService.requireGroup(groupId);
        ProjectCatalog.ProjectInfo project = accessService.requireGroupProject(principal, group);
        if (!academicCatalog.isStudentEnrolled(project.moduleId(), principal.userId())) {
            throw ApiException.forbidden("ACCESS_DENIED", "You are not enrolled in this module");
        }
        if (group.getStatus() != GroupStatus.FORMING) {
            throw ApiException.conflict("GROUP_NOT_FORMING", "This group is no longer accepting members");
        }
        String code = request.inviteCode() == null ? "" : request.inviteCode().trim().toUpperCase();
        if (!code.equals(group.getInviteCode())) {
            throw ApiException.badRequest("INVALID_INVITE_CODE", "Incorrect invite code");
        }
        Instant now = clock.instant();
        if (group.getInviteCodeExpiresAt() != null && !group.getInviteCodeExpiresAt().isAfter(now)) {
            throw ApiException.badRequest("INVITE_CODE_EXPIRED", "This invite code has expired");
        }
        if (redemptionRepository.existsByInviteCodeAndStudentId(code, principal.userId())) {
            throw ApiException.conflict("INVITE_CODE_ALREADY_USED", "You have already used this invite code");
        }
        if (memberRepository.existsByActivityIdAndStudentIdAndLeftAtIsNull(group.getActivityId(), principal.userId())) {
            throw ApiException.conflict("ALREADY_IN_GROUP", "You already belong to a group for this project");
        }
        ensureGroupHasSpace(project, group);

        memberRepository.saveAndFlush(new GroupMember(
                group.getId(), group.getActivityId(), principal.userId(), GroupRole.MEMBER, now));
        redemptionRepository.saveAndFlush(new InviteRedemption(group.getId(), code, principal.userId(), now));
        group.touch(now);
        groupRepository.saveAndFlush(group);
        log(principal, group, "GROUP_JOINED", "PROJECT_GROUP", group.getId());
        return toResponse(group, project.moduleId());
    }

    @Transactional
    public GroupResponse activateGroup(SecurityPrincipal principal, UUID groupId) {
        ProjectGroup group = accessService.requireGroup(groupId);
        accessService.requireManageGroup(principal, group);
        if (group.getStatus() != GroupStatus.FORMING) {
            throw ApiException.conflict("INVALID_GROUP_STATE", "Only forming groups can be activated");
        }
        List<Task> tasks = taskRepository.findAllByGroupIdOrderByCreatedAtAsc(group.getId());
        BigDecimal total = tasks.stream().map(Task::getWeight).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (tasks.isEmpty() || total.compareTo(BigDecimal.valueOf(100)) != 0) {
            throw ApiException.badRequest("TASK_WEIGHTS_MUST_SUM_TO_100",
                    "Task weights must sum to 100 before a group becomes active");
        }
        group.setStatus(GroupStatus.ACTIVE);
        group.touch(clock.instant());
        group = groupRepository.saveAndFlush(group);
        ProjectCatalog.ProjectInfo project = projectCatalog
                .findProject(principal.schoolId(), group.getActivityId())
                .orElseThrow(() -> ApiException.notFound("PROJECT_NOT_FOUND", "Project activity not found"));
        log(principal, group, "GROUP_ACTIVATED", "PROJECT_GROUP", group.getId());
        return toResponse(group, project.moduleId());
    }

    @Transactional
    public void leaveGroup(SecurityPrincipal principal, UUID groupId) {
        ProjectGroup group = accessService.requireGroup(groupId);
        GroupMember member = accessService.requireActiveMember(principal, groupId);
        Instant now = clock.instant();
        member.leave(now);
        memberRepository.saveAndFlush(member);

        if (member.isLeader()) {
            memberRepository.findAllByGroupIdAndLeftAtIsNullOrderByJoinedAtAsc(groupId).stream()
                    .findFirst()
                    .ifPresent(newLeader -> newLeader.setRole(GroupRole.LEADER));
        }
        List<Task> cleared = taskRepository.findByGroupIdAndAssigneeMemberIdAndStatusNotIn(
                groupId, member.getId(), List.of(TaskStatus.APPROVED));
        cleared.forEach(task -> task.update(
                task.getTitle(),
                task.getDescription(),
                null,
                task.getStatus(),
                task.getProgressPercent(),
                task.getWeight(),
                task.getEstimatedHours(),
                task.getDueAt(),
                task.isMilestone(),
                task.getBlockedByTaskId(),
                now
        ));
        if (!cleared.isEmpty()) {
            taskRepository.saveAll(cleared);
        }
        group.touch(now);
        groupRepository.saveAndFlush(group);
        log(principal, group, "GROUP_LEFT", "PROJECT_GROUP", group.getId());
    }

    @Transactional(readOnly = true)
    public GroupResponse getGroup(SecurityPrincipal principal, UUID groupId) {
        ProjectGroup group = accessService.requireGroup(groupId);
        accessService.requireViewGroup(principal, group);
        ProjectCatalog.ProjectInfo project = projectCatalog
                .findProject(principal.schoolId(), group.getActivityId())
                .orElseThrow(() -> ApiException.notFound("PROJECT_NOT_FOUND", "Project activity not found"));
        return toResponse(group, project.moduleId());
    }

    @Transactional(readOnly = true)
    public List<GroupResponse> listGroups(SecurityPrincipal principal, UUID activityId) {
        ProjectCatalog.ProjectInfo project = accessService.requireProject(principal, activityId);
        List<ProjectGroup> groups = accessService.canManageProject(principal, project)
                ? groupRepository.findAllByActivityIdOrderByCreatedAtAsc(activityId)
                : memberRepository.findAllByStudentIdAndLeftAtIsNullOrderByJoinedAtAsc(principal.userId()).stream()
                        .filter(member -> member.getActivityId().equals(activityId))
                        .map(member -> accessService.requireGroup(member.getGroupId()))
                        .toList();
        return groups.stream().map(group -> toResponse(group, project.moduleId())).toList();
    }

    @Transactional(readOnly = true)
    public List<GroupResponse> myGroups(SecurityPrincipal principal) {
        return memberRepository.findAllByStudentIdAndLeftAtIsNullOrderByJoinedAtAsc(principal.userId()).stream()
                .map(member -> {
                    ProjectGroup group = accessService.requireGroup(member.getGroupId());
                    ProjectCatalog.ProjectInfo project = projectCatalog
                            .findProject(principal.schoolId(), group.getActivityId())
                            .orElseThrow(() -> ApiException.notFound("PROJECT_NOT_FOUND", "Project activity not found"));
                    return toResponse(group, project.moduleId());
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<GroupMemberResponse> members(SecurityPrincipal principal, UUID groupId) {
        ProjectGroup group = accessService.requireGroup(groupId);
        accessService.requireViewGroup(principal, group);
        return memberRepository.findAllByGroupIdAndLeftAtIsNullOrderByJoinedAtAsc(groupId).stream()
                .map(this::toMemberResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public GroupProgressResponse progress(SecurityPrincipal principal, UUID groupId) {
        ProjectGroup group = accessService.requireGroup(groupId);
        accessService.requireViewGroup(principal, group);
        ProgressCalculator.Summary summary = progressCalculator.calculate(
                taskRepository.findAllByGroupIdOrderByCreatedAtAsc(groupId));
        return new GroupProgressResponse(
                groupId,
                summary.studentProgress(),
                summary.submittedProgress(),
                summary.approvedProgress(),
                summary.totalWeight(),
                summary.taskCount()
        );
    }

    private GroupResponse toResponse(ProjectGroup group, UUID moduleId) {
        UUID leaderId = memberRepository.findAllByGroupIdAndLeftAtIsNullOrderByJoinedAtAsc(group.getId()).stream()
                .filter(GroupMember::isLeader)
                .map(GroupMember::getStudentId)
                .findFirst()
                .orElse(null);
        int memberCount = memberRepository.findAllByGroupIdAndLeftAtIsNullOrderByJoinedAtAsc(group.getId()).size();
        return new GroupResponse(
                group.getId(),
                group.getActivityId(),
                moduleId,
                group.getName(),
                group.getInviteCode(),
                group.getStatus().name(),
                leaderId,
                memberCount,
                group.getInviteCodeExpiresAt(),
                group.getCreatedAt()
        );
    }

    private GroupMemberResponse toMemberResponse(GroupMember member) {
        return new GroupMemberResponse(
                member.getId(),
                member.getStudentId(),
                member.getRole().name(),
                member.getJoinedAt()
        );
    }

    private void ensureGroupHasSpace(ProjectCatalog.ProjectInfo project, ProjectGroup group) {
        if (project.maxGroupSize() == null) {
            return;
        }
        long count = memberRepository.findAllByGroupIdAndLeftAtIsNullOrderByJoinedAtAsc(group.getId()).size();
        if (count >= project.maxGroupSize()) {
            throw ApiException.conflict("GROUP_FULL", "This group is full");
        }
    }

    private String generateInviteCode() {
        StringBuilder code = new StringBuilder(8);
        for (int i = 0; i < 8; i++) {
            code.append(INVITE_ALPHABET[RANDOM.nextInt(INVITE_ALPHABET.length)]);
        }
        return code.toString();
    }

    private void log(SecurityPrincipal principal, ProjectGroup group, String action,
                     String entityType, UUID entityId) {
        logRepository.saveAndFlush(new ActivityLog(
                group.getSchoolId(),
                group.getId(),
                principal.userId(),
                action,
                entityType,
                entityId,
                "{}",
                clock.instant()
        ));
    }
}
