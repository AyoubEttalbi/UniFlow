package com.uniflow.shared.dto;

import java.time.Instant;
import java.util.UUID;

public record SubmissionVersionResponse(
        UUID id,
        int versionNo,
        String fileName,
        String contentType,
        long sizeBytes,
        String notes,
        UUID createdBy,
        Instant createdAt
) {
}
