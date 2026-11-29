package com.uniflow.shared.dto;

import java.time.Instant;
import java.util.UUID;

public record SubmissionResponse(
        UUID id,
        UUID taskId,
        String status,
        int currentVersionNo,
        Instant submittedAt,
        UUID reviewedBy,
        Instant reviewedAt,
        long version
) {
}
