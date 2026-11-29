package com.uniflow.shared.dto;

import java.time.Instant;
import java.util.UUID;

public record TaskCommentResponse(
        UUID id,
        UUID taskId,
        UUID authorId,
        UUID parentCommentId,
        String body,
        Instant createdAt
) {
}
