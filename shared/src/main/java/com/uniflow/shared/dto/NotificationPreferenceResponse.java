package com.uniflow.shared.dto;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public record NotificationPreferenceResponse(
        String timezone,
        String quietHoursStart,
        String quietHoursEnd,
        boolean emailEnabled,
        List<String> mutedTypes,
        Instant updatedAt
) {
    public NotificationPreferenceResponse {
        mutedTypes = mutedTypes == null ? List.of() : List.copyOf(mutedTypes);
    }
}
