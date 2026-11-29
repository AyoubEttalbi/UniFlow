package com.uniflow.shared.dto;

import java.time.Instant;
import java.util.UUID;

public record MaterialVersionResponse(
        UUID id,
        UUID materialId,
        int versionNo,
        String fileName,
        String contentType,
        long sizeBytes,
        Integer pageCount,
        Instant createdAt
) {
}
