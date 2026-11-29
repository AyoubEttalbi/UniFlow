package com.uniflow.backend.common.event;

import java.time.Instant;
import java.util.UUID;

public record PeerReviewReceivedEvent(
        UUID schoolId,
        UUID groupId,
        UUID taskId,
        UUID reviewerUserId,
        UUID recipientUserId,
        String comment,
        Instant publishedAt
) {
}
