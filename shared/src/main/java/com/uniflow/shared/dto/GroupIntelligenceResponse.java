package com.uniflow.shared.dto;

import java.util.UUID;

public record GroupIntelligenceResponse(
        ContributionResponse contribution,
        GroupHealthResponse health,
        GroupRiskResponse risk
) {
}
