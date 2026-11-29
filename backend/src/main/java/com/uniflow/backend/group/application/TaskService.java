package com.uniflow.backend.group.application;

import com.uniflow.backend.activity.application.ProjectCatalog;
import com.uniflow.backend.common.error.ApiException;
import com.uniflow.backend.common.event.TaskAssignedEvent;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.group.domain.ActivityLog;
import com.uniflow.backend.group.domain.GroupMember;
import com.uniflow.backend.group.domain.GroupStatus;
import com.uniflow.backend.group.domain.ProjectGroup;
import com.uniflow.backend.group.domain.Task;
import com.uniflow.backend.group.domain.TaskComment;
import com.uniflow.backend.group.domain.TaskStatus;
import com.uniflow.backend.group.infrastructure.ActivityLogRepository;
import com.uniflow.backend.group.infrastructure.GroupMemberRepository;
import com.uniflow.backend.group.infrastructure.ProjectGroupRepository;
import com.uniflow.backend.group.infrastructure.TaskCommentRepository;
import com.uniflow.backend.group.infrastructure.TaskRepository;
import com.uniflow.shared.dto.TaskCommentRequest;
import com.uniflow.shared.dto.TaskCommentResponse;
import com.uniflow.shared.dto.TaskProgressRequest;
import com.uniflow.shared.dto.TaskRequest;
import com.uniflow.shared.dto.TaskResponse;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final TaskCommentRepository commentRepository;
    private final GroupMemberRepository memberRepository;
    private final ProjectGroupRepository groupRepository;
    private final ActivityLogRepository logRepository;
    private final GroupAccessService accessService;
    private final ProjectCatalog projectCatalog;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public TaskService(
            TaskRepository taskRepository,
            TaskCommentRepository commentRepository,
            GroupMemberRepository memberRepository,
            ProjectGroupRepository groupRepository,
            ActivityLogRepository logRepository,
            GroupAccessService accessService,
            ProjectCatalog projectCatalog,
            ApplicationEventPublisher eventPublisher,
            Clock clock
    ) {
        this.taskRepository = taskRepository;
        this.commentRepository = commentRepository;
        this.memberRepository = memberRepository;
        this.groupRepository = groupRepository;
        this.logRepository = logRepository;
        this.accessService = accessService;
        this.projectCatalog = projectCatalog;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> listTasks(SecurityPrincipal principal, UUID groupId) {
        ProjectGroup group = accessService.requireGroup(groupId);
        accessService.requireViewGroup(principal, group);
        return taskRepository.findAllByGroupIdOrderByCreatedAtAsc(groupId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TaskResponse getTask(SecurityPrincipal principal, UUID taskId) {
        Task task = requireTask(taskId);
        requireAccess(principal, task, false);
        return toResponse(task);
    }

    @Transactional
    public TaskResponse createTask(SecurityPrincipal principal, UUID groupId, TaskRequest request) {
        ProjectGroup group = groupRepository.findByIdForUpdate(groupId)
                .orElseThrow(() -> ApiException.notFound("GROUP_NOT_FOUND", "Group not found"));
        requireWriteAccess(principal, group);
        requireGroupOpen(group);
        validateRequest(request);
        requireStatusAllowed(principal, group, parseStatus(request.status()));

        Instant now = clock.instant();
        Task task = new Task(
                groupId,
                request.title().trim(),
                request.description(),
                request.weight(),
                request.estimatedHours(),
                request.dueAt(),
                Boolean.TRUE.equals(request.milestone()),
                validateBlocker(groupId, request.blockedByTaskId(), null),
                principal.userId()
        );
        task.update(
                task.getTitle(),
                task.getDescription(),
                validateAssignee(groupId, request.assigneeMemberId()),
                parseStatus(request.status()),
                request.progressPercent() == null ? 0 : request.progressPercent(),
                request.weight(),
                request.estimatedHours(),
                request.dueAt(),
                Boolean.TRUE.equals(request.milestone()),
                task.getBlockedByTaskId(),
                now
        );
        task = taskRepository.saveAndFlush(task);
        validateWeightsIfActive(group);
        log(principal, group, "TASK_CREATED", "TASK", task.getId());
        publishAssignment(group, task, now);
        return toResponse(task);
    }

    @Transactional
    public TaskResponse updateTask(SecurityPrincipal principal, UUID taskId, TaskRequest request) {
        Task task = requireTask(taskId);
        ProjectGroup group = groupRepository.findByIdForUpdate(task.getGroupId())
                .orElseThrow(() -> ApiException.notFound("GROUP_NOT_FOUND", "Group not found"));
        requireWriteAccess(principal, group);
        requireGroupOpen(group);
        validateRequest(request);
        requireStatusAllowed(principal, group, parseStatus(request.status()));
        if (request.version() != null && request.version() != task.getVersion()) {
            throw ApiException.conflict("STALE_TASK", "The task was changed by another user");
        }
        UUID previousAssignee = task.getAssigneeMemberId();

        task.update(
                request.title().trim(),
                request.description(),
                validateAssignee(group.getId(), request.assigneeMemberId()),
                parseStatus(request.status()),
                request.progressPercent() == null ? task.getProgressPercent() : request.progressPercent(),
                request.weight(),
                request.estimatedHours(),
                request.dueAt(),
                Boolean.TRUE.equals(request.milestone()),
                validateBlocker(group.getId(), request.blockedByTaskId(), task.getId()),
                clock.instant()
        );
        task = taskRepository.saveAndFlush(task);
        validateWeightsIfActive(group);
        log(principal, group, "TASK_UPDATED", "TASK", task.getId());
        if (task.getAssigneeMemberId() != null
                && !task.getAssigneeMemberId().equals(previousAssignee)) {
            publishAssignment(group, task, clock.instant());
        }
        return toResponse(task);
    }

    @Transactional
    public void deleteTask(SecurityPrincipal principal, UUID taskId) {
        Task task = requireTask(taskId);
        ProjectGroup group = groupRepository.findByIdForUpdate(task.getGroupId())
                .orElseThrow(() -> ApiException.notFound("GROUP_NOT_FOUND", "Group not found"));
        requireWriteAccess(principal, group);
        if (task.getStatus() == TaskStatus.SUBMITTED || task.getStatus() == TaskStatus.APPROVED) {
            throw ApiException.conflict("INVALID_TASK_STATE", "Submitted or approved tasks cannot be deleted");
        }
        taskRepository.delete(task);
        taskRepository.flush();
        validateWeightsIfActive(group);
        log(principal, group, "TASK_DELETED", "TASK", task.getId());
    }

    @Transactional(readOnly = true)
    public List<TaskCommentResponse> listComments(SecurityPrincipal principal, UUID taskId) {
        Task task = requireTask(taskId);
        requireAccess(principal, task, false);
        return commentRepository.findAllByTaskIdAndDeletedAtIsNullOrderByCreatedAtAsc(taskId).stream()
                .map(this::toCommentResponse)
                .toList();
    }

    @Transactional
    public TaskCommentResponse addComment(SecurityPrincipal principal, UUID taskId, TaskCommentRequest request) {
        Task task = requireTask(taskId);
        requireAccess(principal, task, true);
        String body = request.body() == null ? "" : request.body().trim();
        if (body.isBlank()) {
            throw ApiException.badRequest("EMPTY_COMMENT", "Comment body is required");
        }
        UUID parentId = request.parentCommentId();
        if (parentId != null) {
            TaskComment parent = commentRepository.findByIdAndTaskId(parentId, taskId)
                    .orElseThrow(() -> ApiException.badRequest("INVALID_PARENT_COMMENT", "Parent comment not found on this task"));
            parentId = parent.getId();
        }
        TaskComment comment = commentRepository.saveAndFlush(new TaskComment(
                taskId, principal.userId(), parentId, body, clock.instant()));
        ProjectGroup group = accessService.requireGroup(task.getGroupId());
        log(principal, group, "TASK_COMMENT_ADDED", "TASK_COMMENT", comment.getId());
        return toCommentResponse(comment);
    }

    @Transactional
    public TaskResponse updateProgress(SecurityPrincipal principal, UUID taskId, TaskProgressRequest request) {
        Task current = requireTask(taskId);
        TaskRequest full = new TaskRequest(
                current.getTitle(),
                current.getDescription(),
                current.getAssigneeMemberId(),
                request.status(),
                request.progressPercent(),
                current.getWeight(),
                current.getEstimatedHours(),
                current.getDueAt(),
                current.isMilestone(),
                current.getBlockedByTaskId(),
                request.version()
        );
        return updateTask(principal, taskId, full);
    }

    private void requireStatusAllowed(SecurityPrincipal principal, ProjectGroup group, TaskStatus status) {
        boolean manager = accessService.canManageProject(
                principal, accessService.requireGroupProject(principal, group));
        if (status == TaskStatus.APPROVED && !manager) {
            throw ApiException.forbidden("ACCESS_DENIED", "Only teachers can approve tasks");
        }
    }

    private Task requireTask(UUID taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> ApiException.notFound("TASK_NOT_FOUND", "Task not found"));
    }

    private void requireAccess(SecurityPrincipal principal, Task task, boolean write) {
        ProjectGroup group = accessService.requireGroup(task.getGroupId());
        if (write) {
            requireWriteAccess(principal, group);
        } else {
            accessService.requireViewGroup(principal, group);
        }
    }

    private void requireWriteAccess(SecurityPrincipal principal, ProjectGroup group) {
        ProjectCatalog.ProjectInfo project = accessService.requireGroupProject(principal, group);
        if (accessService.canManageProject(principal, project)) {
            return;
        }
        accessService.requireActiveMember(principal, group.getId());
    }

    private void requireGroupOpen(ProjectGroup group) {
        if (group.getStatus() == GroupStatus.SUBMITTED || group.getStatus() == GroupStatus.ARCHIVED) {
            throw ApiException.conflict("INVALID_GROUP_STATE", "This group is no longer editable");
        }
    }

    private void validateRequest(TaskRequest request) {
        String title = request.title() == null ? "" : request.title().trim();
        if (title.isBlank() || title.length() > 200) {
            throw ApiException.badRequest("INVALID_TASK_TITLE", "Task title must be 1 to 200 characters");
        }
        if (request.weight() == null || request.weight().signum() <= 0
                || request.weight().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw ApiException.badRequest("INVALID_TASK_WEIGHT", "Task weight must be greater than 0 and at most 100");
        }
        if (request.estimatedHours() != null && request.estimatedHours().signum() < 0) {
            throw ApiException.badRequest("INVALID_TASK_HOURS", "Estimated hours cannot be negative");
        }
        int progress = request.progressPercent() == null ? 0 : request.progressPercent();
        if (progress < 0 || progress > 100) {
            throw ApiException.badRequest("INVALID_TASK_PROGRESS", "Progress must be between 0 and 100");
        }
    }

    private UUID validateAssignee(UUID groupId, UUID assigneeMemberId) {
        if (assigneeMemberId == null) {
            return null;
        }
        GroupMember member = memberRepository.findByIdAndGroupId(assigneeMemberId, groupId)
                .orElseThrow(() -> ApiException.badRequest("INVALID_ASSIGNEE", "Assignee must belong to this group"));
        if (member.getLeftAt() != null) {
            throw ApiException.badRequest("INVALID_ASSIGNEE", "Assignee is no longer an active member");
        }
        return member.getId();
    }

    private UUID validateBlocker(UUID groupId, UUID blockedByTaskId, UUID currentTaskId) {
        if (blockedByTaskId == null) {
            return null;
        }
        if (blockedByTaskId.equals(currentTaskId)) {
            throw ApiException.badRequest("INVALID_BLOCKER", "A task cannot block itself");
        }
        Task blocker = taskRepository.findByIdAndGroupId(blockedByTaskId, groupId)
                .orElseThrow(() -> ApiException.badRequest("INVALID_BLOCKER", "Blocker must belong to this group"));
        return blocker.getId();
    }

    private void validateWeightsIfActive(ProjectGroup group) {
        if (group.getStatus() != GroupStatus.ACTIVE) {
            return;
        }
        BigDecimal total = taskRepository.findAllByGroupIdOrderByCreatedAtAsc(group.getId()).stream()
                .map(Task::getWeight)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.compareTo(BigDecimal.valueOf(100)) != 0) {
            throw ApiException.badRequest("TASK_WEIGHTS_MUST_SUM_TO_100",
                    "Task weights must sum to 100 while the group is active");
        }
    }

    private TaskStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return TaskStatus.PENDING;
        }
        try {
            return TaskStatus.valueOf(status.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw ApiException.badRequest("INVALID_TASK_STATUS", "Unknown task status");
        }
    }

    private TaskResponse toResponse(Task task) {
        return new TaskResponse(
                task.getId(),
                task.getGroupId(),
                task.getTitle(),
                task.getDescription(),
                task.getAssigneeMemberId(),
                task.getStatus().name(),
                task.getProgressPercent(),
                task.getWeight(),
                task.getEstimatedHours(),
                task.getDueAt(),
                task.isMilestone(),
                task.getBlockedByTaskId(),
                task.getVersion(),
                task.getCreatedAt(),
                task.getUpdatedAt()
        );
    }

    private TaskCommentResponse toCommentResponse(TaskComment comment) {
        return new TaskCommentResponse(
                comment.getId(),
                comment.getTaskId(),
                comment.getAuthorId(),
                comment.getParentCommentId(),
                comment.getBody(),
                comment.getCreatedAt()
        );
    }

    private void publishAssignment(ProjectGroup group, Task task, Instant at) {
        UUID assigneeUserId = accessService.requireStudentIdForMember(group.getId(), task.getAssigneeMemberId());
        if (assigneeUserId == null) {
            return;
        }
        eventPublisher.publishEvent(new TaskAssignedEvent(
                group.getSchoolId(), task.getId(), group.getId(), task.getTitle(),
                assigneeUserId, task.getDueAt(), at));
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
