package com.uniflow.shared.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PeerReviewResponse(
        UUID id,
        UUID groupId,
        UUID reviewerMemberId,
        UUID revieweeMemberId,
        String reviewerLabel,
        String revieweeLabel,
        UUID taskId,
        BigDecimal score,
        String comment,
        Instant createdAt
) {
}
