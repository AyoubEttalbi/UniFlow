package com.uniflow.backend.notification.application;

import com.uniflow.backend.academic.application.AcademicCatalog;
import com.uniflow.backend.academic.application.ModuleInfo;
import com.uniflow.backend.activity.domain.Activity;
import com.uniflow.backend.common.error.ApiException;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.notification.domain.Notification;
import com.uniflow.backend.notification.infrastructure.NotificationRepository;
import com.uniflow.shared.dto.NotificationResponse;
import com.uniflow.shared.dto.PageResponse;
import com.uniflow.shared.dto.UnreadCountResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final AcademicCatalog academicCatalog;
    private final Clock clock;

    public NotificationService(
            NotificationRepository notificationRepository,
            AcademicCatalog academicCatalog,
            Clock clock
    ) {
        this.notificationRepository = notificationRepository;
        this.academicCatalog = academicCatalog;
        this.clock = clock;
    }

    @Transactional
    public void notifyActivityPublished(Activity activity, ModuleInfo module) {
        Set<UUID> studentIds = academicCatalog.findActiveStudentIds(activity.getModuleId());
        if (studentIds.isEmpty()) {
            return;
        }
        Instant now = clock.instant();
        String deadline = activity.getDueAt() == null ? "No deadline" : "Due " + activity.getDueAt();
        List<Notification> notifications = studentIds.stream()
                .map(studentId -> new Notification(
                        activity.getSchoolId(),
                        studentId,
                        "ACTIVITY_PUBLISHED",
                        "New " + activity.getType().name().toLowerCase() + ": " + activity.getTitle(),
                        module.code() + " — " + deadline,
                        now
                ))
                .toList();
        notificationRepository.saveAll(notifications);
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> list(
            SecurityPrincipal principal,
            boolean unreadOnly,
            int page,
            int size
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        PageRequest pageRequest = PageRequest.of(safePage, safeSize);
        Page<Notification> notifications = unreadOnly
                ? notificationRepository.findAllByUserIdAndReadAtIsNullOrderByCreatedAtDesc(principal.userId(), pageRequest)
                : notificationRepository.findAllByUserIdOrderByCreatedAtDesc(principal.userId(), pageRequest);

        List<NotificationResponse> content = notifications.getContent().stream()
                .map(this::toResponse)
                .toList();
        return new PageResponse<>(
                content,
                notifications.getNumber(),
                notifications.getSize(),
                notifications.getTotalElements(),
                notifications.getTotalPages()
        );
    }

    @Transactional
    public void markRead(SecurityPrincipal principal, UUID notificationId) {
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, principal.userId())
                .orElseThrow(() -> ApiException.notFound("NOTIFICATION_NOT_FOUND", "Notification not found"));
        notification.markRead(clock.instant());
        notificationRepository.save(notification);
    }

    @Transactional(readOnly = true)
    public UnreadCountResponse unreadCount(SecurityPrincipal principal) {
        return new UnreadCountResponse(
                notificationRepository.countByUserIdAndReadAtIsNull(principal.userId())
        );
    }

    private NotificationResponse toResponse(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getTitle(),
                notification.getBody(),
                notification.getReadAt() != null,
                notification.getCreatedAt(),
                notification.getReadAt()
        );
    }
}
