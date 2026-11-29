package com.uniflow.shared.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record GroupRiskResponse(
        UUID groupId,
        String status,
        BigDecimal velocityHoursPerDay,
        BigDecimal remainingEffortHours,
        Instant projectedFinish,
        Instant deadline,
        int daysLate,
        String explanation
) {
}
