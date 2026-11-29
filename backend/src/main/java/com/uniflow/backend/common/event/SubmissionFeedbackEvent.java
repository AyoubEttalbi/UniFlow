package com.uniflow.backend.common.event;

import java.time.Instant;
import java.util.UUID;

public record SubmissionFeedbackEvent(
        UUID schoolId,
        UUID submissionId,
        UUID taskId,
        UUID studentId,
        UUID reviewerId,
        String decision,
        String feedback,
        Instant publishedAt
) {
}
