package com.uniflow.backend.group.application;

import com.uniflow.backend.common.error.ApiException;
import com.uniflow.backend.common.event.SubmissionFeedbackEvent;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.common.storage.StorageService;
import com.uniflow.backend.common.storage.StoredFile;
import com.uniflow.backend.activity.application.ProjectCatalog;
import com.uniflow.backend.group.domain.ActivityLog;
import com.uniflow.backend.group.domain.ProjectGroup;
import com.uniflow.backend.group.domain.SubmissionStatus;
import com.uniflow.backend.group.domain.SubmissionVersion;
import com.uniflow.backend.group.domain.Task;
import com.uniflow.backend.group.domain.TaskStatus;
import com.uniflow.backend.group.domain.TaskSubmission;
import com.uniflow.backend.group.infrastructure.ActivityLogRepository;
import com.uniflow.backend.group.infrastructure.ProjectGroupRepository;
import com.uniflow.backend.group.infrastructure.SubmissionVersionRepository;
import com.uniflow.backend.group.infrastructure.TaskRepository;
import com.uniflow.backend.group.infrastructure.TaskSubmissionRepository;
import com.uniflow.shared.dto.ReviewRequest;
import com.uniflow.shared.dto.SubmissionQueueItem;
import com.uniflow.shared.dto.SubmissionResponse;
import com.uniflow.shared.dto.SubmissionVersionResponse;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class SubmissionService {

    private static final long MAX_FILE_BYTES = 20L * 1024 * 1024;
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "application/pdf", "application/zip", "application/x-zip-compressed",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "text/plain", "text/markdown", "image/png", "image/jpeg"
    );

    private final TaskSubmissionRepository submissionRepository;
    private final SubmissionVersionRepository versionRepository;
    private final TaskRepository taskRepository;
    private final ActivityLogRepository logRepository;
    private final ProjectGroupRepository groupRepository;
    private final ProjectCatalog projectCatalog;
    private final EvaluationPort evaluationPort;
    private final StorageService storageService;
    private final GroupAccessService accessService;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public SubmissionService(
            TaskSubmissionRepository submissionRepository,
            SubmissionVersionRepository versionRepository,
            TaskRepository taskRepository,
            ActivityLogRepository logRepository,
            ProjectGroupRepository groupRepository,
            ProjectCatalog projectCatalog,
            EvaluationPort evaluationPort,
            StorageService storageService,
            GroupAccessService accessService,
            ApplicationEventPublisher eventPublisher,
            Clock clock
    ) {
        this.submissionRepository = submissionRepository;
        this.versionRepository = versionRepository;
        this.taskRepository = taskRepository;
        this.logRepository = logRepository;
        this.groupRepository = groupRepository;
        this.projectCatalog = projectCatalog;
        this.evaluationPort = evaluationPort;
        this.storageService = storageService;
        this.accessService = accessService;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public SubmissionResponse submit(SecurityPrincipal principal, UUID taskId,
                                     MultipartFile file, String notes) {
        if (!principal.hasRole("STUDENT")) {
            throw ApiException.forbidden("ACCESS_DENIED", "Only students can submit work");
        }
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> ApiException.notFound("TASK_NOT_FOUND", "Task not found"));
        ProjectGroup group = accessService.requireGroup(task.getGroupId());
        accessService.requireViewGroup(principal, group);
        accessService.requireActiveMember(principal, group.getId());
        if (task.getStatus() == TaskStatus.APPROVED) {
            throw ApiException.conflict("INVALID_TASK_STATE", "Approved tasks cannot be resubmitted");
        }

        byte[] content = validateFile(file);
        Instant now = clock.instant();
        TaskSubmission submission = submissionRepository.findByTaskId(taskId)
                .orElseGet(() -> new TaskSubmission(taskId, principal.userId()));
        if (!submission.allowsResubmission() && submission.getId() != null) {
            throw ApiException.conflict("INVALID_SUBMISSION_STATE", "This submission cannot be updated");
        }
        submission = submissionRepository.saveAndFlush(submission);

        int versionNo = submission.getCurrentVersionNo() + 1;
        StoredFile stored = storageService.store("submissions/" + submission.getId(), content);
        deleteFileAfterRollback(stored.storageKey());
        SubmissionVersion version = new SubmissionVersion(
                submission.getId(), versionNo, sanitizeFileName(file.getOriginalFilename()),
                stored.storageKey(), normalizeContentType(file.getContentType()), stored.sizeBytes(),
                stored.checksumSha256(), trimToNull(notes), principal.userId(), now
        );
        try {
            versionRepository.saveAndFlush(version);
        } catch (RuntimeException exception) {
            storageService.delete(stored.storageKey());
            throw exception;
        }

        submission.submit(versionNo, now);
        submission = submissionRepository.saveAndFlush(submission);
        task.update(task.getTitle(), task.getDescription(), task.getAssigneeMemberId(),
                TaskStatus.SUBMITTED, task.getProgressPercent(), task.getWeight(),
                task.getEstimatedHours(), task.getDueAt(), task.isMilestone(),
                task.getBlockedByTaskId(), now);
        taskRepository.saveAndFlush(task);
        log(group, principal.userId(), "SUBMISSION_SUBMITTED", "TASK_SUBMISSION", submission.getId());
        return toResponse(submission);
    }

    @Transactional
    public SubmissionResponse review(SecurityPrincipal principal, UUID submissionId, ReviewRequest request) {
        TaskSubmission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> ApiException.notFound("SUBMISSION_NOT_FOUND", "Submission not found"));
        Task task = taskRepository.findById(submission.getTaskId())
                .orElseThrow(() -> ApiException.notFound("TASK_NOT_FOUND", "Task not found"));
        ProjectGroup group = accessService.requireGroup(task.getGroupId());
        accessService.requireManageGroup(principal, group);

        String decision = request.decision() == null ? "" : request.decision().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("APPROVE", "REQUEST_CHANGES", "UNDER_REVIEW").contains(decision)) {
            throw ApiException.badRequest("INVALID_REVIEW_DECISION", "Unknown review decision");
        }
        requireValidTransition(submission.getStatus(), decision);

        Instant now = clock.instant();
        BigDecimal score = request.score();
        BigDecimal maxScore = request.maxScore() == null ? BigDecimal.valueOf(100) : request.maxScore();
        if (maxScore.signum() <= 0) {
            throw ApiException.badRequest("INVALID_SCORE", "maxScore must be positive");
        }
        if (score != null && (score.signum() < 0 || score.compareTo(maxScore) > 0)) {
            throw ApiException.badRequest("INVALID_SCORE", "Score must be between 0 and maxScore");
        }

        SubmissionStatus nextStatus;
        TaskStatus taskStatus;
        if (decision.equals("APPROVE")) {
            nextStatus = SubmissionStatus.APPROVED;
            taskStatus = TaskStatus.APPROVED;
        } else if (decision.equals("REQUEST_CHANGES")) {
            nextStatus = SubmissionStatus.CHANGES_REQUESTED;
            taskStatus = TaskStatus.IN_PROGRESS;
        } else {
            nextStatus = SubmissionStatus.UNDER_REVIEW;
            taskStatus = TaskStatus.SUBMITTED;
        }
        submission.review(nextStatus, principal.userId(), now);
        submissionRepository.saveAndFlush(submission);

        task.update(task.getTitle(), task.getDescription(), task.getAssigneeMemberId(), taskStatus,
                taskStatus == TaskStatus.APPROVED ? 100 : task.getProgressPercent(),
                task.getWeight(), task.getEstimatedHours(), task.getDueAt(), task.isMilestone(),
                task.getBlockedByTaskId(), now);
        taskRepository.saveAndFlush(task);

        String feedback = trimToNull(request.feedback());
        if (score != null || feedback != null) {
            evaluationPort.recordSubmissionReview(
                    submissionId, group.getId(), principal.userId(), score, maxScore, feedback, now);
        }
        log(group, principal.userId(), "SUBMISSION_" + decision, "TASK_SUBMISSION", submissionId);
        UUID studentId = accessService.requireStudentIdForMember(group.getId(), task.getAssigneeMemberId());
        if (studentId != null) {
            eventPublisher.publishEvent(new SubmissionFeedbackEvent(
                    group.getSchoolId(), submissionId, task.getId(), studentId, principal.userId(),
                    decision, feedback, now));
        }
        return toResponse(submission);
    }

    @Transactional(readOnly = true)
    public List<SubmissionQueueItem> queue(SecurityPrincipal principal, UUID activityId) {
        ProjectCatalog.ProjectInfo project = projectCatalog.findProject(principal.schoolId(), activityId)
                .orElseThrow(() -> ApiException.notFound("PROJECT_NOT_FOUND", "Project activity not found"));
        accessService.requireManageProject(principal, project);
        List<ProjectGroup> groups = groupRepository.findAllByActivityIdOrderByCreatedAtAsc(activityId);
        if (groups.isEmpty()) {
            return List.of();
        }
        Map<UUID, String> groupNames = groups.stream()
                .collect(Collectors.toMap(ProjectGroup::getId, ProjectGroup::getName));
        Map<UUID, Task> tasks = taskRepository.findAllByGroupIdInOrderByCreatedAtAsc(
                        groups.stream().map(ProjectGroup::getId).toList())
                .stream().collect(Collectors.toMap(Task::getId, Function.identity()));
        List<TaskSubmission> submissions = submissionRepository.findAllByTaskIdIn(tasks.keySet());
        return submissions.stream()
                .map(submission -> {
                    Task task = tasks.get(submission.getTaskId());
                    ProjectGroup group = groups.stream()
                            .filter(candidate -> candidate.getId().equals(task.getGroupId()))
                            .findFirst().orElse(null);
                    return new SubmissionQueueItem(
                            submission.getId(),
                            task.getId(),
                            task.getTitle(),
                            task.getGroupId(),
                            group == null ? groupNames.get(task.getGroupId()) : group.getName(),
                            submission.getStatus().name(),
                            submission.getCurrentVersionNo(),
                            submission.getSubmittedAt()
                    );
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public SubmissionResponse getSubmission(SecurityPrincipal principal, UUID taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> ApiException.notFound("TASK_NOT_FOUND", "Task not found"));
        ProjectGroup group = accessService.requireGroup(task.getGroupId());
        accessService.requireViewGroup(principal, group);
        TaskSubmission submission = submissionRepository.findByTaskId(taskId)
                .orElseThrow(() -> ApiException.notFound("SUBMISSION_NOT_FOUND", "Submission not found"));
        return toResponse(submission);
    }

    @Transactional(readOnly = true)
    public List<SubmissionVersionResponse> versions(SecurityPrincipal principal, UUID submissionId) {
        TaskSubmission submission = requireSubmission(submissionId);
        requireSubmissionAccess(principal, submission);
        return versionRepository.findAllBySubmissionIdOrderByVersionNoDesc(submissionId).stream()
                .map(this::toVersionResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<com.uniflow.shared.dto.EvaluationResponse> history(SecurityPrincipal principal, UUID submissionId) {
        TaskSubmission submission = requireSubmission(submissionId);
        requireSubmissionAccess(principal, submission);
        return evaluationPort.history(submissionId);
    }

    @Transactional(readOnly = true)
    public DownloadedVersion download(SecurityPrincipal principal, UUID submissionId, int versionNo) {
        TaskSubmission submission = requireSubmission(submissionId);
        requireSubmissionAccess(principal, submission);
        SubmissionVersion version = versionRepository.findBySubmissionIdAndVersionNo(submissionId, versionNo)
                .orElseThrow(() -> ApiException.notFound("VERSION_NOT_FOUND", "Submission version not found"));
        try {
            return new DownloadedVersion(
                    version.getFileName(), version.getContentType(), storageService.load(version.getStorageKey()));
        } catch (IllegalStateException exception) {
            throw ApiException.notFound("FILE_NOT_FOUND", "The submitted file is no longer available");
        }
    }

    private TaskSubmission requireSubmission(UUID submissionId) {
        return submissionRepository.findById(submissionId)
                .orElseThrow(() -> ApiException.notFound("SUBMISSION_NOT_FOUND", "Submission not found"));
    }

    private void requireSubmissionAccess(SecurityPrincipal principal, TaskSubmission submission) {
        Task task = taskRepository.findById(submission.getTaskId())
                .orElseThrow(() -> ApiException.notFound("TASK_NOT_FOUND", "Task not found"));
        ProjectGroup group = accessService.requireGroup(task.getGroupId());
        accessService.requireViewGroup(principal, group);
    }

    private void requireValidTransition(SubmissionStatus current, String decision) {
        boolean valid = switch (current) {
            case SUBMITTED, RESUBMITTED -> Set.of("UNDER_REVIEW", "APPROVE", "REQUEST_CHANGES").contains(decision);
            case UNDER_REVIEW -> Set.of("APPROVE", "REQUEST_CHANGES").contains(decision);
            default -> false;
        };
        if (!valid) {
            throw ApiException.conflict("INVALID_TRANSITION",
                    "Cannot " + decision + " a submission in status " + current);
        }
    }

    private byte[] validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("EMPTY_FILE", "A submission file is required");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw ApiException.badRequest("FILE_TOO_LARGE", "Submissions are limited to 20 MB");
        }
        String contentType = normalizeContentType(file.getContentType());
        if (!ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw ApiException.badRequest("INVALID_FILE_TYPE", "This file type is not allowed");
        }
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read submitted file", exception);
        }
        if (!hasValidMagicBytes(contentType, content)) {
            throw ApiException.badRequest("INVALID_FILE_CONTENT", "File content does not match its type");
        }
        return content;
    }

    private boolean hasValidMagicBytes(String contentType, byte[] content) {
        if (content.length == 0) {
            return false;
        }
        return switch (contentType) {
            case "application/pdf" -> startsWith(content, new byte[]{'%', 'P', 'D', 'F', '-'});
            case "application/zip", "application/x-zip-compressed",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" ->
                    startsWith(content, new byte[]{'P', 'K', 3, 4})
                            || startsWith(content, new byte[]{'P', 'K', 5, 6})
                            || startsWith(content, new byte[]{'P', 'K', 7, 8});
            case "image/png" -> startsWith(content,
                    new byte[]{(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10});
            case "image/jpeg" -> startsWith(content, new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});
            case "text/plain", "text/markdown" -> new String(content, StandardCharsets.UTF_8)
                    .chars().noneMatch(character -> character == 0);
            default -> false;
        };
    }

    private boolean startsWith(byte[] content, byte[] prefix) {
        if (content.length < prefix.length) {
            return false;
        }
        for (int index = 0; index < prefix.length; index++) {
            if (content[index] != prefix[index]) {
                return false;
            }
        }
        return true;
    }

    private String normalizeContentType(String contentType) {
        return contentType == null ? "application/octet-stream" : contentType.split(";", 2)[0].trim().toLowerCase(Locale.ROOT);
    }

    private String sanitizeFileName(String original) {
        if (original == null || original.isBlank()) {
            return "submission";
        }
        String name = original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}]", "").trim();
        if (name.isBlank()) {
            return "submission";
        }
        return name.length() > 255 ? name.substring(0, 255) : name;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private void deleteFileAfterRollback(String storageKey) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != TransactionSynchronization.STATUS_COMMITTED) {
                    try {
                        storageService.delete(storageKey);
                    } catch (RuntimeException ignored) {
                    }
                }
            }
        });
    }

    private void log(ProjectGroup group, UUID actorId, String action, String entityType, UUID entityId) {
        logRepository.saveAndFlush(new ActivityLog(
                group.getSchoolId(), group.getId(), actorId, action, entityType, entityId,
                "{}", clock.instant()));
    }

    private SubmissionResponse toResponse(TaskSubmission submission) {
        return new SubmissionResponse(
                submission.getId(), submission.getTaskId(), submission.getStatus().name(),
                submission.getCurrentVersionNo(), submission.getSubmittedAt(), submission.getReviewedBy(),
                submission.getReviewedAt(), submission.getVersion());
    }

    private SubmissionVersionResponse toVersionResponse(SubmissionVersion version) {
        return new SubmissionVersionResponse(
                version.getId(), version.getVersionNo(), version.getFileName(), version.getContentType(),
                version.getSizeBytes(), version.getNotes(), version.getCreatedBy(), version.getCreatedAt());
    }

    public record DownloadedVersion(String fileName, String contentType, byte[] content) {
    }
}
