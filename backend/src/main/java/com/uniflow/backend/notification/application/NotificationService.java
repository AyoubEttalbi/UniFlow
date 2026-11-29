package com.uniflow.backend.notification.application;

import com.uniflow.backend.common.error.ApiException;
import com.uniflow.backend.common.event.ActivityPublishedEvent;
import com.uniflow.backend.common.event.AnnouncementPublishedEvent;
import com.uniflow.backend.common.event.MaterialPublishedEvent;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.notification.domain.Notification;
import com.uniflow.backend.notification.infrastructure.NotificationRepository;
import com.uniflow.shared.dto.NotificationResponse;
import com.uniflow.shared.dto.PageResponse;
import com.uniflow.shared.dto.UnreadCountResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class NotificationService {

    private static final int TITLE_MAX_LENGTH = 200;
    private static final int BATCH_SIZE = 200;

    private final NotificationRepository notificationRepository;
    private final Clock clock;

    public NotificationService(
            NotificationRepository notificationRepository,
            Clock clock
    ) {
        this.notificationRepository = notificationRepository;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onActivityPublished(ActivityPublishedEvent event) {
        List<UUID> studentIds = new ArrayList<>(event.studentIds());
        if (studentIds.isEmpty()) {
            return;
        }
        String title = truncate("New " + event.activityType().toLowerCase() + ": " + event.title(), TITLE_MAX_LENGTH);
        String deadline = event.dueAt() == null ? "No deadline" : "Due " + event.dueAt();
        String body = truncate(event.moduleCode() + " — " + deadline, 2000);
        String payload = "{\"activityId\":\"" + event.activityId() + "\",\"moduleId\":\"" + event.moduleId() + "\"}";

        for (int from = 0; from < studentIds.size(); from += BATCH_SIZE) {
            List<UUID> batch = studentIds.subList(from, Math.min(from + BATCH_SIZE, studentIds.size()));
            List<Notification> notifications = batch.stream()
                    .map(studentId -> new Notification(
                            event.schoolId(),
                            studentId,
                            event.activityId(),
                            "ACTIVITY_PUBLISHED",
                            title,
                            body,
                            payload,
                            event.publishedAt(),
                            null
                    ))
                    .toList();
            notificationRepository.saveAll(notifications);
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAnnouncementPublished(AnnouncementPublishedEvent event) {
        List<UUID> studentIds = List.copyOf(event.studentIds());
        if (studentIds.isEmpty()) {
            return;
        }
        String title = truncate("Announcement: " + event.title(), TITLE_MAX_LENGTH);
        String body = truncate(event.body(), 2000);
        String payload = "{\"moduleId\":\"" + event.moduleId() + "\"}";
        for (int from = 0; from < studentIds.size(); from += BATCH_SIZE) {
            List<UUID> batch = studentIds.subList(from, Math.min(from + BATCH_SIZE, studentIds.size()));
            List<Notification> notifications = batch.stream()
                    .map(studentId -> new Notification(
                            event.schoolId(),
                            studentId,
                            null,
                            "ANNOUNCEMENT",
                            title,
                            body,
                            payload,
                            event.publishedAt(),
                            null
                    ))
                    .toList();
            notificationRepository.saveAll(notifications);
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onMaterialPublished(MaterialPublishedEvent event) {
        List<UUID> studentIds = List.copyOf(event.studentIds());
        if (studentIds.isEmpty()) {
            return;
        }
        String title = truncate("New course material: " + event.title(), TITLE_MAX_LENGTH);
        String body = truncate("A new PDF is available for your module.", 2000);
        String payload = "{\"materialId\":\"" + event.materialId() + "\",\"moduleId\":\"" + event.moduleId() + "\"}";
        for (int from = 0; from < studentIds.size(); from += BATCH_SIZE) {
            List<UUID> batch = studentIds.subList(from, Math.min(from + BATCH_SIZE, studentIds.size()));
            notificationRepository.saveAll(batch.stream()
                    .map(studentId -> new Notification(
                            event.schoolId(), studentId, null, "MATERIAL_PUBLISHED",
                            title, body, payload, event.publishedAt(), null))
                    .toList());
        }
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
        Instant now = clock.instant();
        Page<Notification> notifications = unreadOnly
                ? notificationRepository.findActiveUnreadByUserId(principal.userId(), now, pageRequest)
                : notificationRepository.findActiveByUserId(principal.userId(), now, pageRequest);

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
                notificationRepository.countActiveUnreadByUserId(principal.userId(), clock.instant())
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

    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
