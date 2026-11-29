package com.uniflow.backend.notification.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.uniflow.backend.common.port.NotificationPushPort;
import com.uniflow.backend.notification.domain.Notification;
import com.uniflow.backend.notification.domain.NotificationPreference;
import com.uniflow.backend.notification.domain.QuietHoursPolicy;
import com.uniflow.backend.notification.infrastructure.NotificationRepository;
import com.uniflow.shared.dto.NotificationEvent;
import org.springframework.stereotype.Service;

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
        Notification saved = notificationRepository.saveAndFlush(new Notification(
                schoolId, userId, activityId, type, truncate(title, 200), truncate(body, 2000),
                payloadJson, dedupKey, createdAt, deliverAt, null));
        if (!deliverAt.isAfter(clock.instant())) {
            pushPort.push(userId, new NotificationEvent(
                    saved.getId(), type, saved.getTitle(), saved.getBody(), safePayload, saved.getCreatedAt()));
        }
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
