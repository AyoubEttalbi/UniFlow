package com.uniflow.backend.notification.application;

import com.uniflow.backend.common.error.ApiException;
import com.uniflow.backend.common.event.ActivityPublishedEvent;
import com.uniflow.backend.common.event.AnnouncementPublishedEvent;
import com.uniflow.backend.common.event.MaterialPublishedEvent;
import com.uniflow.backend.common.event.PeerReviewReceivedEvent;
import com.uniflow.backend.common.event.SubmissionFeedbackEvent;
import com.uniflow.backend.common.event.TaskAssignedEvent;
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
import java.util.Map;
import java.util.UUID;

@Service
public class NotificationService {

    private static final int TITLE_MAX_LENGTH = 200;

    private final NotificationRepository notificationRepository;
    private final NotificationDispatcher dispatcher;
    private final Clock clock;

    public NotificationService(
            NotificationRepository notificationRepository,
            NotificationDispatcher dispatcher,
            Clock clock
    ) {
        this.notificationRepository = notificationRepository;
        this.dispatcher = dispatcher;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onActivityPublished(ActivityPublishedEvent event) {
        String title = truncate("New " + event.activityType().toLowerCase() + ": " + event.title(), TITLE_MAX_LENGTH);
        String deadline = event.dueAt() == null ? "No deadline" : "Due " + event.dueAt();
        String body = truncate(event.moduleCode() + " — " + deadline, 2000);
        Map<String, Object> payload = Map.of("activityId", event.activityId(), "moduleId", event.moduleId());
        for (UUID studentId : event.studentIds()) {
            dispatcher.dispatch(event.schoolId(), studentId, event.activityId(), "ACTIVITY_PUBLISHED",
                    title, body, payload, "activity-published:" + event.activityId(), event.publishedAt());
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAnnouncementPublished(AnnouncementPublishedEvent event) {
        String title = truncate("Announcement: " + event.title(), TITLE_MAX_LENGTH);
        String body = truncate(event.body(), 2000);
        Map<String, Object> payload = Map.of("moduleId", event.moduleId());
        String dedupKey = "announcement:" + event.moduleId() + ":" + event.publishedAt();
        for (UUID studentId : event.studentIds()) {
            dispatcher.dispatch(event.schoolId(), studentId, null, "ANNOUNCEMENT",
                    title, body, payload, dedupKey, event.publishedAt());
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onMaterialPublished(MaterialPublishedEvent event) {
        String title = truncate("New course material: " + event.title(), TITLE_MAX_LENGTH);
        Map<String, Object> payload = Map.of("materialId", event.materialId(), "moduleId", event.moduleId());
        for (UUID studentId : event.studentIds()) {
            dispatcher.dispatch(event.schoolId(), studentId, null, "MATERIAL_PUBLISHED",
                    title, "A new PDF is available for your module.", payload,
                    "material-published:" + event.materialId(), event.publishedAt());
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTaskAssigned(TaskAssignedEvent event) {
        if (event.assigneeId() == null) {
            return;
        }
        String title = truncate("Task assigned: " + event.taskTitle(), TITLE_MAX_LENGTH);
        String body = truncate(event.dueAt() == null ? "A group task was assigned to you."
                : "Due " + event.dueAt(), 2000);
        Map<String, Object> payload = Map.of("taskId", event.taskId(), "groupId", event.groupId());
        dispatcher.dispatch(event.schoolId(), event.assigneeId(), null, "TASK_ASSIGNED",
                title, body, payload, "task-assigned:" + event.taskId() + ":" + event.assigneeId(),
                event.publishedAt());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSubmissionFeedback(SubmissionFeedbackEvent event) {
        if (event.studentId() == null) {
            return;
        }
        String title = truncate("Feedback on your submission: " + event.decision(), TITLE_MAX_LENGTH);
        String body = truncate(event.feedback() == null ? "Your submission was reviewed." : event.feedback(), 2000);
        Map<String, Object> payload = Map.of("submissionId", event.submissionId(), "taskId", event.taskId());
        dispatcher.dispatch(event.schoolId(), event.studentId(), null, "SUBMISSION_FEEDBACK",
                title, body, payload, "submission-feedback:" + event.submissionId() + ":" + event.publishedAt(),
                event.publishedAt());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPeerReviewReceived(PeerReviewReceivedEvent event) {
        if (event.recipientUserId() == null || event.recipientUserId().equals(event.reviewerUserId())) {
            return;
        }
        String title = truncate("A teammate reviewed your work", TITLE_MAX_LENGTH);
        String body = truncate(event.comment() == null ? "You received a new peer review." : event.comment(), 2000);
        Map<String, Object> payload = Map.of("groupId", event.groupId(), "taskId", event.taskId());
        dispatcher.dispatch(event.schoolId(), event.recipientUserId(), null, "PEER_REVIEW_RECEIVED",
                title, body, payload, "peer-review:" + event.groupId() + ":" + event.taskId() + ":"
                        + event.recipientUserId() + ":" + event.publishedAt(), event.publishedAt());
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
