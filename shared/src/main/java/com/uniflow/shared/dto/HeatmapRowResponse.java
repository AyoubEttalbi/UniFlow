package com.uniflow.shared.dto;

import java.util.List;
import java.util.UUID;

public record HeatmapRowResponse(
        UUID groupId,
        String groupName,
        String healthSeverity,
        String riskStatus,
        List<HeatmapCellResponse> cells
) {
    public HeatmapRowResponse {
        cells = cells == null ? List.of() : List.copyOf(cells);
    }
}
