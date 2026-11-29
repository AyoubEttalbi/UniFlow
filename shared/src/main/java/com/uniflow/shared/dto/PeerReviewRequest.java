package com.uniflow.shared.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record PeerReviewRequest(UUID revieweeMemberId, UUID taskId, BigDecimal score, String comment) {
}
