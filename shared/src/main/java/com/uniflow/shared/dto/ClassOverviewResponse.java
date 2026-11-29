package com.uniflow.shared.dto;

import java.util.List;
import java.util.UUID;

public record ClassOverviewResponse(
        UUID activityId,
        List<GroupOverviewResponse> groups,
        List<GroupOverviewResponse> atRisk,
        List<GroupOverviewResponse> ranking,
        List<InactiveStudentResponse> inactiveStudents
) {
    public ClassOverviewResponse {
        groups = groups == null ? List.of() : List.copyOf(groups);
        atRisk = atRisk == null ? List.of() : List.copyOf(atRisk);
        ranking = ranking == null ? List.of() : List.copyOf(ranking);
        inactiveStudents = inactiveStudents == null ? List.of() : List.copyOf(inactiveStudents);
    }
}
