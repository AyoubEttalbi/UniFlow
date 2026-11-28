package com.uniflow.shared.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record PlannerDashboardResponse(
        String role,
        Instant generatedAt,
        BigDecimal totalRemainingHours,
        BigDecimal recommendedDailyHours,
        boolean highWorkload,
        int farthestDeadlineDays,
        List<WorkloadItem> todayPlan,
        List<WorkloadItem> upcoming,
        List<WorkloadItem> overdue,
        List<PlannerModule> modules
) {
    public PlannerDashboardResponse {
        todayPlan = todayPlan == null ? List.of() : List.copyOf(todayPlan);
        upcoming = upcoming == null ? List.of() : List.copyOf(upcoming);
        overdue = overdue == null ? List.of() : List.copyOf(overdue);
        modules = modules == null ? List.of() : List.copyOf(modules);
    }
}
