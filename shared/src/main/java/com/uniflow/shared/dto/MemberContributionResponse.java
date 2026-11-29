package com.uniflow.shared.dto;

import java.math.BigDecimal;

public record MemberContributionResponse(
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
