package com.uniflow.shared.dto;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public record NotificationEvent(
        UUID id,
        String type,
        String title,
        String body,
        Map<String, Object> payload,
        Instant createdAt
) {
    public NotificationEvent {
        payload = payload == null ? Map.of() : Map.copyOf(payload);
    }
}
