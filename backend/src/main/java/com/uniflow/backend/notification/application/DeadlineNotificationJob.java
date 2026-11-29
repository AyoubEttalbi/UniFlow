package com.uniflow.backend.notification.application;

import com.uniflow.backend.common.port.DeadlineSource;
import com.uniflow.backend.notification.domain.Notification;
import com.uniflow.backend.notification.infrastructure.NotificationRepository;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

@Component
public class DeadlineNotificationJob {

    private final DeadlineSource deadlineSource;
    private final NotificationDispatcher dispatcher;
    private final NotificationRepository notificationRepository;
    private final Clock clock;
    private volatile boolean closed;

    @Value("${app.notification.deadline-horizon-hours:48}")
    private long horizonHours;

    public DeadlineNotificationJob(DeadlineSource deadlineSource,
                                   NotificationDispatcher dispatcher,
                                   NotificationRepository notificationRepository,
                                   Clock clock) {
        this.deadlineSource = deadlineSource;
        this.dispatcher = dispatcher;
        this.notificationRepository = notificationRepository;
        this.clock = clock;
    }

    @Scheduled(initialDelayString = "${app.notification.deadline-scan-initial-delay-ms:30000}",
            fixedDelayString = "${app.notification.deadline-scan-interval-ms:3600000}")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void scan() {
        if (closed) {
            return;
        }
        Instant now = clock.instant();
        for (DeadlineSource.DeadlineCandidate candidate
                : deadlineSource.findUpcoming(now, Duration.ofHours(horizonHours))) {
            long hours = Math.max(1, (Duration.between(now, candidate.dueAt()).toMinutes() + 59) / 60);
            String title = "Deadline in " + hours + "h: " + candidate.title();
            String body = candidate.moduleCode() + " — " + candidate.activityType().toLowerCase()
                    + " is due soon.";
            Map<String, Object> payload = Map.of(
                    "activityId", candidate.activityId(),
                    "moduleId", candidate.moduleId());
            for (java.util.UUID studentId : candidate.studentIds()) {
                dispatcher.dispatch(candidate.schoolId(), studentId, candidate.activityId(),
                        "DEADLINE_SOON", title, body, payload,
                        "deadline-soon:" + candidate.activityId() + ":" + candidate.dueAt(), now);
            }
        }
    }

    @Scheduled(initialDelayString = "${app.notification.release-initial-delay-ms:60000}",
            fixedDelayString = "${app.notification.release-interval-ms:60000}")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void releaseDeferred() {
        if (closed) {
            return;
        }
        for (Notification notification : notificationRepository.findDueUnpushed(
                clock.instant(), PageRequest.of(0, 200))) {
            dispatcher.pushDeferred(notification);
        }
    }

    @PreDestroy
    public void stop() {
        closed = true;
    }
}
