package com.uniflow.shared.dto;

import java.util.List;
import java.util.UUID;

public record HeatmapResponse(
        UUID activityId,
        List<String> milestones,
        List<HeatmapRowResponse> groups
) {
    public HeatmapResponse {
        milestones = milestones == null ? List.of() : List.copyOf(milestones);
        groups = groups == null ? List.of() : List.copyOf(groups);
    }
}
