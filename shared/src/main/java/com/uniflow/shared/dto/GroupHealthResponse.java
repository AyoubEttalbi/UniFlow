package com.uniflow.shared.dto;

import java.util.List;
import java.util.UUID;

public record GroupHealthResponse(
        UUID groupId,
        String severity,
        List<HealthFlagResponse> flags,
        String explanation
) {
    public GroupHealthResponse {
        flags = flags == null ? List.of() : List.copyOf(flags);
    }
}
