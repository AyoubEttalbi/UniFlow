package com.uniflow.backend.notification.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.uniflow.backend.common.port.NotificationPushPort;
import com.uniflow.backend.notification.domain.Notification;
import com.uniflow.backend.notification.domain.NotificationPreference;
import com.uniflow.backend.notification.domain.QuietHoursPolicy;
import com.uniflow.backend.notification.infrastructure.NotificationRepository;
import com.uniflow.shared.dto.NotificationEvent;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;

@Service
public class NotificationDispatcher {

    private final NotificationRepository notificationRepository;
    private final NotificationPreferenceService preferenceService;
    private final NotificationPushPort pushPort;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public NotificationDispatcher(
            NotificationRepository notificationRepository,
            NotificationPreferenceService preferenceService,
            NotificationPushPort pushPort,
            ObjectMapper objectMapper,
            Clock clock
    ) {
        this.notificationRepository = notificationRepository;
        this.preferenceService = preferenceService;
        this.pushPort = pushPort;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    public void dispatch(
            UUID schoolId,
            UUID userId,
            UUID activityId,
            String type,
            String title,
            String body,
            Map<String, Object> payload,
            String dedupKey,
            Instant createdAt
    ) {
        if (dedupKey != null && notificationRepository.existsByUserIdAndTypeAndDedupKey(userId, type, dedupKey)) {
            return;
        }
        NotificationPreference preference = preferenceService.getOrCreate(userId);
        if (Arrays.asList(preference.getMutedTypes()).contains(type)) {
            return;
        }
        Instant deliverAt = QuietHoursPolicy.releaseAt(
                createdAt, preference.getTimezone(), preference.getQuietHoursStart(), preference.getQuietHoursEnd());
        if (deliverAt == null) {
            deliverAt = createdAt;
        }
        Map<String, Object> safePayload = payload == null ? Map.of() : payload;
        String payloadJson;
        try {
            payloadJson = objectMapper.writeValueAsString(safePayload);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Could not serialize notification payload", exception);
        }
        Notification saved;
        try {
            saved = notificationRepository.saveAndFlush(new Notification(
                    schoolId, userId, activityId, type, truncate(title, 200), truncate(body, 2000),
                    payloadJson, dedupKey, createdAt, deliverAt, null));
        } catch (DataIntegrityViolationException duplicate) {
            return;
        }
        if (!deliverAt.isAfter(clock.instant())) {
            pushAfterCommit(saved, safePayload);
        }
    }

    public void pushDeferred(Notification notification) {
        Map<String, Object> payload;
        try {
            payload = objectMapper.readValue(notification.getPayload() == null
                    ? "{}" : notification.getPayload(), new TypeReference<Map<String, Object>>() {
            });
        } catch (JsonProcessingException exception) {
            payload = Map.of();
        }
        pushNow(notification, payload);
        notification.markPushed(clock.instant());
        notificationRepository.save(notification);
    }

    private void pushAfterCommit(Notification notification, Map<String, Object> payload) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    pushNow(notification, payload);
                }
            });
        } else {
            pushNow(notification, payload);
        }
    }

    private void pushNow(Notification notification, Map<String, Object> payload) {
        pushPort.push(notification.getUserId(), new NotificationEvent(
                notification.getId(), notification.getType(), notification.getTitle(),
                notification.getBody(), payload, notification.getCreatedAt()));
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
