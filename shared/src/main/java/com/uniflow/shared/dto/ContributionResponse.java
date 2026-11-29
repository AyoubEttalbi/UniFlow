package com.uniflow.shared.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ContributionResponse(
        UUID groupId,
        BigDecimal totalContribution,
        ContributionWeightsResponse weights,
        List<String> activeComponents,
        List<MemberContributionResponse> members
) {
    public ContributionResponse {
        activeComponents = activeComponents == null ? List.of() : List.copyOf(activeComponents);
        members = members == null ? List.of() : List.copyOf(members);
    }
}
