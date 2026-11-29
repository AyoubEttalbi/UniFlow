package com.uniflow.backend.notification.application;

import com.uniflow.backend.common.port.DeadlineSource;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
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
    private final Clock clock;
    private volatile boolean closed;

    @Value("${app.notification.deadline-horizon-hours:48}")
    private long horizonHours;

    public DeadlineNotificationJob(DeadlineSource deadlineSource,
                                   NotificationDispatcher dispatcher,
                                   Clock clock) {
        this.deadlineSource = deadlineSource;
        this.dispatcher = dispatcher;
        this.clock = clock;
    }

    @Scheduled(initialDelayString = "30000",
            fixedDelayString = "${app.notification.deadline-scan-interval-ms:3600000}")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void scan() {
        if (closed) {
            return;
        }
        Instant now = clock.instant();
        for (DeadlineSource.DeadlineCandidate candidate
                : deadlineSource.findUpcoming(now, Duration.ofHours(horizonHours))) {
            long hours = Math.max(1, Duration.between(now, candidate.dueAt()).toHours());
            String title = "Deadline in " + hours + "h: " + candidate.title();
            String body = candidate.moduleCode() + " — " + candidate.activityType().toLowerCase()
                    + " is due soon.";
            Map<String, Object> payload = Map.of(
                    "activityId", candidate.activityId(),
                    "moduleId", candidate.moduleId());
            for (java.util.UUID studentId : candidate.studentIds()) {
                dispatcher.dispatch(candidate.schoolId(), studentId, candidate.activityId(),
                        "DEADLINE_SOON", title, body, payload,
                        "deadline-soon:" + candidate.activityId(), now);
            }
        }
    }

    @PreDestroy
    public void stop() {
        closed = true;
    }
}
