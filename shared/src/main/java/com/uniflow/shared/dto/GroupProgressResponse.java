package com.uniflow.shared.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record GroupProgressResponse(
        UUID groupId,
        BigDecimal studentProgress,
        BigDecimal submittedProgress,
        BigDecimal approvedProgress,
        BigDecimal totalWeight,
        int taskCount
) {
}
