package com.uniflow.shared.dto;

import java.time.Instant;
import java.util.UUID;

public record AttachmentResponse(
        UUID id,
        String fileName,
        String contentType,
        long sizeBytes,
        String checksumSha256,
        Instant createdAt,
        String downloadUrl
) {
}
