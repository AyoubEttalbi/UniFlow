package com.uniflow.shared.dto;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public record NotificationPreferenceRequest(
        String timezone,
        String quietHoursStart,
        String quietHoursEnd,
        boolean emailEnabled,
        List<String> mutedTypes
) {
    public NotificationPreferenceRequest {
        mutedTypes = mutedTypes == null ? List.of() : List.copyOf(mutedTypes);
    }
}
