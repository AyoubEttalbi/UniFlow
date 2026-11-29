package com.uniflow.shared.dto;

import java.math.BigDecimal;

public record HeatmapCellResponse(
        String milestone,
        String status,
        BigDecimal progress,
        boolean blocked
) {
}
