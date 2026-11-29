package com.uniflow.backend.activity.application;

import com.uniflow.backend.academic.application.AcademicCatalog;
import com.uniflow.backend.academic.application.ModuleInfo;
import com.uniflow.backend.activity.domain.Activity;
import com.uniflow.backend.activity.domain.ActivityAttachment;
import com.uniflow.backend.activity.domain.ActivityCompletion;
import com.uniflow.backend.activity.domain.ActivityStatus;
import com.uniflow.backend.activity.domain.ActivityType;
import com.uniflow.backend.activity.domain.CompletionStatus;
import com.uniflow.backend.activity.infrastructure.ActivityAttachmentRepository;
import com.uniflow.backend.activity.infrastructure.ActivityCompletionRepository;
import com.uniflow.backend.activity.infrastructure.ActivityRepository;
import com.uniflow.backend.common.error.ApiException;
import com.uniflow.backend.common.event.ActivityPublishedEvent;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.common.storage.StorageService;
import com.uniflow.backend.common.storage.StoredFile;
import com.uniflow.shared.dto.ActivityRequest;
import com.uniflow.shared.dto.ActivityResponse;
import com.uniflow.shared.dto.AttachmentResponse;
import com.uniflow.shared.dto.UpdateCompletionRequest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ActivityService {

    private static final long MAX_ATTACHMENT_BYTES = 20L * 1024 * 1024;
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "application/pdf",
            "application/zip",
            "application/x-zip-compressed",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "text/plain",
            "text/markdown",
            "image/png",
            "image/jpeg"
    );

    private final ActivityRepository activityRepository;
    private final ActivityCompletionRepository completionRepository;
    private final ActivityAttachmentRepository attachmentRepository;
    private final AcademicCatalog academicCatalog;
    private final ActivityAccessService accessService;
    private final ActivityMapper activityMapper;
    private final StorageService storageService;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public ActivityService(
            ActivityRepository activityRepository,
            ActivityCompletionRepository completionRepository,
            ActivityAttachmentRepository attachmentRepository,
            AcademicCatalog academicCatalog,
            ActivityAccessService accessService,
            ActivityMapper activityMapper,
            StorageService storageService,
            ApplicationEventPublisher eventPublisher,
            Clock clock
    ) {
        this.activityRepository = activityRepository;
        this.completionRepository = completionRepository;
        this.attachmentRepository = attachmentRepository;
        this.academicCatalog = academicCatalog;
        this.accessService = accessService;
        this.activityMapper = activityMapper;
        this.storageService = storageService;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public ActivityResponse createActivity(SecurityPrincipal principal, UUID moduleId, ActivityRequest request) {
        ModuleInfo module = academicCatalog.findModule(principal.schoolId(), moduleId)
                .orElseThrow(() -> ApiException.notFound("MODULE_NOT_FOUND", "Module not found"));
        if (!principal.hasRole("ADMIN") && !module.teacherId().equals(principal.userId())) {
            throw ApiException.forbidden("ACCESS_DENIED", "You can only create activities in modules you teach");
        }

        ActivityType type = parseType(request.type());
        validateFields(request, false);
        boolean allowStudentGroups = type == ActivityType.PROJECT
                && (request.allowStudentGroups() == null || request.allowStudentGroups());
        Short maxGroupSize = type == ActivityType.PROJECT ? shortOf(request.maxGroupSize()) : null;

        Activity activity = new Activity(
                principal.schoolId(),
                moduleId,
                type,
                request.title().trim(),
                request.description(),
                request.startsAt(),
                request.dueAt(),
                request.estimatedHours(),
                request.weight(),
                shortOf(request.manualPriority()),
                allowStudentGroups,
                maxGroupSize,
                principal.userId()
        );
        activity = activityRepository.save(activity);
        return activityMapper.toResponse(activity, module, null, List.of());
    }

    @Transactional
    public ActivityResponse updateActivity(SecurityPrincipal principal, UUID activityId, ActivityRequest request) {
        Activity activity = loadActivity(activityId);
        accessService.requireManage(activity, principal);
        if (activity.getStatus() == ActivityStatus.CLOSED || activity.getStatus() == ActivityStatus.ARCHIVED) {
            throw ApiException.conflict("INVALID_ACTIVITY_STATE", "Closed or archived activities cannot be edited");
        }

        ActivityType type = parseType(request.type());
        validateFields(request, activity.getStatus() == ActivityStatus.PUBLISHED);
        boolean allowStudentGroups = type == ActivityType.PROJECT
                && (request.allowStudentGroups() == null || request.allowStudentGroups());
        Short maxGroupSize = type == ActivityType.PROJECT ? shortOf(request.maxGroupSize()) : null;

        activity.update(
                type,
                request.title().trim(),
                request.description(),
                request.startsAt(),
                request.dueAt(),
                request.estimatedHours(),
                request.weight(),
                shortOf(request.manualPriority()),
                allowStudentGroups,
                maxGroupSize,
                clock.instant()
        );
        activity = activityRepository.save(activity);
        ModuleInfo module = academicCatalog.findModule(activity.getSchoolId(), activity.getModuleId()).orElse(null);
        return activityMapper.toResponse(activity, module, null, List.of());
    }

    @Transactional
    public void deleteActivity(SecurityPrincipal principal, UUID activityId) {
        Activity activity = loadActivity(activityId);
        accessService.requireManage(activity, principal);
        if (activity.getStatus() != ActivityStatus.DRAFT) {
            throw ApiException.conflict("INVALID_ACTIVITY_STATE", "Only draft activities can be deleted");
        }
        List<String> storageKeys = attachmentRepository.findAllByActivityIdOrderByCreatedAtAsc(activityId).stream()
                .map(ActivityAttachment::getStorageKey)
                .toList();
        activityRepository.delete(activity);
        storageKeys.forEach(this::deleteFileAfterCommit);
    }

    @Transactional
    public ActivityResponse publishActivity(SecurityPrincipal principal, UUID activityId) {
        Activity activity = loadActivity(activityId);
        accessService.requireManage(activity, principal);
        if (activity.getStatus() != ActivityStatus.DRAFT) {
            throw ApiException.conflict("INVALID_ACTIVITY_STATE", "Only draft activities can be published");
        }
        validateFieldsForPublish(activity);
        activity.setStatus(ActivityStatus.PUBLISHED);
        activity.setUpdatedAt(clock.instant());
        activity = activityRepository.saveAndFlush(activity);
        ModuleInfo module = academicCatalog.findModule(activity.getSchoolId(), activity.getModuleId()).orElse(null);
        if (module != null) {
            Set<UUID> studentIds = academicCatalog.findActiveStudentIds(activity.getModuleId());
            if (!studentIds.isEmpty()) {
                eventPublisher.publishEvent(new ActivityPublishedEvent(
                        activity.getId(),
                        activity.getSchoolId(),
                        activity.getModuleId(),
                        module.code(),
                        activity.getType().name(),
                        activity.getTitle(),
                        activity.getDueAt(),
                        studentIds.stream().toList(),
                        clock.instant()
                ));
            }
        }
        return activityMapper.toResponse(activity, module, null, List.of());
    }

    @Transactional
    public ActivityResponse closeActivity(SecurityPrincipal principal, UUID activityId) {
        Activity activity = loadActivity(activityId);
        accessService.requireManage(activity, principal);
        if (activity.getStatus() != ActivityStatus.PUBLISHED) {
            throw ApiException.conflict("INVALID_ACTIVITY_STATE", "Only published activities can be closed");
        }
        activity.setStatus(ActivityStatus.CLOSED);
        activity.setUpdatedAt(clock.instant());
        activity = activityRepository.saveAndFlush(activity);
        ModuleInfo module = academicCatalog.findModule(activity.getSchoolId(), activity.getModuleId()).orElse(null);
        return activityMapper.toResponse(activity, module, null, List.of());
    }

    @Transactional
    public ActivityResponse archiveActivity(SecurityPrincipal principal, UUID activityId) {
        Activity activity = loadActivity(activityId);
        accessService.requireManage(activity, principal);
        if (activity.getStatus() != ActivityStatus.PUBLISHED && activity.getStatus() != ActivityStatus.CLOSED) {
            throw ApiException.conflict("INVALID_ACTIVITY_STATE", "Only published or closed activities can be archived");
        }
        activity.setStatus(ActivityStatus.ARCHIVED);
        activity.setUpdatedAt(clock.instant());
        activity = activityRepository.saveAndFlush(activity);
        ModuleInfo module = academicCatalog.findModule(activity.getSchoolId(), activity.getModuleId()).orElse(null);
        return activityMapper.toResponse(activity, module, null, List.of());
    }

    @Transactional(readOnly = true)
    public ActivityResponse getActivity(SecurityPrincipal principal, UUID activityId) {
        Activity activity = loadActivity(activityId);
        accessService.requireView(activity, principal);
        ModuleInfo module = academicCatalog.findModule(activity.getSchoolId(), activity.getModuleId()).orElse(null);
        ActivityCompletion completion = principal.hasRole("STUDENT")
                ? completionRepository.findByActivityIdAndStudentId(activityId, principal.userId()).orElse(null)
                : null;
        List<ActivityAttachment> attachments = attachmentRepository.findAllByActivityIdOrderByCreatedAtAsc(activityId);
        return activityMapper.toResponse(activity, module, completion, attachments);
    }

    @Transactional
    public ActivityResponse updateCompletion(
            SecurityPrincipal principal,
            UUID activityId,
            UpdateCompletionRequest request
    ) {
        Activity activity = loadActivity(activityId);
        if (activity.getStatus() != ActivityStatus.PUBLISHED) {
            throw ApiException.conflict("INVALID_ACTIVITY_STATE", "Only published activities can be updated");
        }
        if (activity.getType() == ActivityType.PROJECT) {
            throw ApiException.badRequest(
                    "COMPLETION_NOT_ALLOWED",
                    "Project progress is tracked through group tasks"
            );
        }
        if (!academicCatalog.isStudentEnrolled(activity.getModuleId(), principal.userId())) {
            throw ApiException.forbidden("ACCESS_DENIED", "You are not enrolled in this module");
        }

        CompletionStatus status = parseCompletionStatus(request.status());
        Instant now = clock.instant();
        BigDecimal remaining;
        Instant completedAt = null;
        if (status == CompletionStatus.COMPLETED) {
            remaining = BigDecimal.ZERO.setScale(2);
            completedAt = now;
        } else {
            remaining = request.remainingHours() == null
                    ? activity.getEstimatedHours()
                    : request.remainingHours();
        }

        ActivityCompletion completion = completionRepository
                .findByActivityIdAndStudentId(activityId, principal.userId())
                .orElseGet(() -> new ActivityCompletion(activityId, principal.userId()));
        completion.update(status, remaining, completedAt, now);
        completionRepository.saveAndFlush(completion);

        ModuleInfo module = academicCatalog.findModule(activity.getSchoolId(), activity.getModuleId()).orElse(null);
        return activityMapper.toResponse(activity, module, completion, List.of());
    }

    @Transactional(readOnly = true)
    public List<AttachmentResponse> listAttachments(SecurityPrincipal principal, UUID activityId) {
        Activity activity = loadActivity(activityId);
        accessService.requireView(activity, principal);
        return attachmentRepository.findAllByActivityIdOrderByCreatedAtAsc(activityId).stream()
                .map(activityMapper::toAttachmentResponse)
                .toList();
    }

    @Transactional
    public AttachmentResponse uploadAttachment(
            SecurityPrincipal principal,
            UUID activityId,
            MultipartFile file
    ) {
        Activity activity = loadActivity(activityId);
        accessService.requireManage(activity, principal);
        if (activity.getStatus() == ActivityStatus.ARCHIVED) {
            throw ApiException.conflict("INVALID_ACTIVITY_STATE", "Archived activities cannot receive attachments");
        }
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("EMPTY_FILE", "An attachment file is required");
        }
        if (file.getSize() > MAX_ATTACHMENT_BYTES) {
            throw ApiException.badRequest("FILE_TOO_LARGE", "Attachments are limited to 20 MB");
        }

        String contentType = normalizeContentType(file.getContentType());
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read uploaded file", exception);
        }
        validateFile(contentType, content);

        StoredFile storedFile = storageService.store("activities/" + activityId, content);
        ActivityAttachment attachment = new ActivityAttachment(
                activityId,
                sanitizeFileName(file.getOriginalFilename()),
                storedFile.storageKey(),
                contentType,
                storedFile.sizeBytes(),
                storedFile.checksumSha256(),
                principal.userId()
        );
        try {
            attachment = attachmentRepository.saveAndFlush(attachment);
        } catch (RuntimeException exception) {
            deleteFileQuietly(storedFile.storageKey());
            throw exception;
        }
        deleteFileAfterRollback(storedFile.storageKey());
        return activityMapper.toAttachmentResponse(attachment);
    }

    @Transactional(readOnly = true)
    public DownloadedAttachment downloadAttachment(
            SecurityPrincipal principal,
            UUID activityId,
            UUID attachmentId
    ) {
        Activity activity = loadActivity(activityId);
        accessService.requireView(activity, principal);
        ActivityAttachment attachment = attachmentRepository.findByIdAndActivityId(attachmentId, activityId)
                .orElseThrow(() -> ApiException.notFound("ATTACHMENT_NOT_FOUND", "Attachment not found"));
        try {
            return new DownloadedAttachment(
                    attachment.getFileName(),
                    attachment.getContentType(),
                    storageService.load(attachment.getStorageKey())
            );
        } catch (IllegalStateException exception) {
            throw ApiException.notFound("FILE_NOT_FOUND", "The attachment file is no longer available");
        }
    }

    @Transactional
    public void deleteAttachment(SecurityPrincipal principal, UUID activityId, UUID attachmentId) {
        Activity activity = loadActivity(activityId);
        accessService.requireManage(activity, principal);
        ActivityAttachment attachment = attachmentRepository.findByIdAndActivityId(attachmentId, activityId)
                .orElseThrow(() -> ApiException.notFound("ATTACHMENT_NOT_FOUND", "Attachment not found"));
        attachmentRepository.delete(attachment);
        deleteFileAfterCommit(attachment.getStorageKey());
    }

    private Activity loadActivity(UUID activityId) {
        return activityRepository.findById(activityId)
                .orElseThrow(() -> ApiException.notFound("ACTIVITY_NOT_FOUND", "Activity not found"));
    }

    private void validateFields(ActivityRequest request, boolean published) {
        if (request.startsAt() != null && request.dueAt() != null && request.startsAt().isAfter(request.dueAt())) {
            throw ApiException.badRequest("INVALID_DATES", "Start date must be before the due date");
        }
        ActivityType type = parseType(request.type());
        if (published && type != ActivityType.COURSE && request.dueAt() == null) {
            throw ApiException.badRequest("DUE_DATE_REQUIRED", "Published TD, TP, PROJECT and EXAM activities need a due date");
        }
    }

    private void validateFieldsForPublish(Activity activity) {
        if (activity.getType() != ActivityType.COURSE && activity.getDueAt() == null) {
            throw ApiException.badRequest("DUE_DATE_REQUIRED", "Published TD, TP, PROJECT and EXAM activities need a due date");
        }
        if (activity.getStartsAt() != null
                && activity.getDueAt() != null
                && activity.getStartsAt().isAfter(activity.getDueAt())) {
            throw ApiException.badRequest("INVALID_DATES", "Start date must be before the due date");
        }
    }

    private ActivityType parseType(String type) {
        try {
            return ActivityType.valueOf(type.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw ApiException.badRequest("INVALID_ACTIVITY_TYPE", "Unknown activity type");
        }
    }

    private CompletionStatus parseCompletionStatus(String status) {
        try {
            return CompletionStatus.valueOf(status.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw ApiException.badRequest("INVALID_COMPLETION_STATUS", "Unknown completion status");
        }
    }

    private Short shortOf(Integer value) {
        return value == null ? null : value.shortValue();
    }

    private String normalizeContentType(String contentType) {
        if (contentType == null) {
            return "application/octet-stream";
        }
        return contentType.split(";", 2)[0].trim().toLowerCase(Locale.ROOT);
    }

    private void validateFile(String contentType, byte[] content) {
        if (!ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw ApiException.badRequest("INVALID_FILE_TYPE", "This file type is not allowed");
        }
        boolean validMagic = switch (contentType) {
            case "application/pdf" -> startsWith(content, "%PDF-");
            case "application/zip", "application/x-zip-compressed",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" -> startsWith(content, "PK");
            case "image/png" -> startsWith(content, new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47});
            case "image/jpeg" -> startsWith(content, new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});
            default -> true;
        };
        if (!validMagic) {
            throw ApiException.badRequest("INVALID_FILE_TYPE", "The file content does not match its declared type");
        }
    }

    private boolean startsWith(byte[] content, String prefix) {
        return startsWith(content, prefix.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
    }

    private boolean startsWith(byte[] content, byte[] prefix) {
        if (content.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (content[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }

    private String sanitizeFileName(String originalName) {
        if (originalName == null || originalName.isBlank()) {
            return "attachment";
        }
        String normalized = originalName.replace('\\', '/');
        int slash = normalized.lastIndexOf('/');
        String fileName = slash >= 0 ? normalized.substring(slash + 1) : normalized;
        fileName = fileName.replaceAll("[\\p{Cntrl}]", "").trim();
        if (fileName.isBlank()) {
            return "attachment";
        }
        return fileName.length() > 255 ? fileName.substring(0, 255) : fileName;
    }

    private void deleteFileQuietly(String storageKey) {
        try {
            storageService.delete(storageKey);
        } catch (RuntimeException ignored) {
        }
    }

    private void deleteFileAfterCommit(String storageKey) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            deleteFileQuietly(storageKey);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                deleteFileQuietly(storageKey);
            }
        });
    }

    private void deleteFileAfterRollback(String storageKey) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != TransactionSynchronization.STATUS_COMMITTED) {
                    deleteFileQuietly(storageKey);
                }
            }
        });
    }

    public record DownloadedAttachment(String fileName, String contentType, byte[] content) {
    }
}
