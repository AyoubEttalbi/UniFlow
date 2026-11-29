package com.uniflow.shared.dto;

import java.time.Instant;
import java.util.UUID;

public record QuizResponse(
        UUID id,
        UUID moduleId,
        UUID materialVersionId,
        String title,
        String difficulty,
        String status,
        int questionCount,
        Instant createdAt
) {
}
