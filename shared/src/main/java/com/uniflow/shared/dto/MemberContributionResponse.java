package com.uniflow.shared.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record MemberContributionResponse(
        UUID memberId,
        String label,
        BigDecimal contribution,
        BigDecimal acceptedEffortShare,
        BigDecimal deliverablesShare,
        BigDecimal peerReviewShare,
        BigDecimal teacherEvaluationShare,
        BigDecimal approvedEffortHours,
        long approvedDeliverables
) {
}
